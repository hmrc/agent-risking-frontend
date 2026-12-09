/*
 * Copyright 2023 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.agentriskingfrontend.services.individual

import com.softwaremill.quicklens.*
import play.api.mvc.RequestHeader
import uk.gov.hmrc.agentriskingbackend.shared.InternalUserId
import uk.gov.hmrc.agentriskingbackend.shared.Nino
import uk.gov.hmrc.agentriskingbackend.shared.PersonReference
import uk.gov.hmrc.agentriskingbackend.shared.PersonReferenceGenerator
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseReference
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualDateOfBirth
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualNino.FromAuth
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetails
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetailsId
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualSaUtr
import uk.gov.hmrc.agentriskingbackend.shared.individual.ProvidedDetailsState
import uk.gov.hmrc.agentriskingbackend.shared.lists.IndividualName
import uk.gov.hmrc.agentriskingfrontend.connectors.IndividualProvidedDetailsConnector
import uk.gov.hmrc.agentriskingfrontend.models.citizendetails.CitizenDetails
import uk.gov.hmrc.agentriskingfrontend.util.RequestAwareLogging

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class IndividualProvideDetailsService @Inject() (
  individualProvideDetailsConnector: IndividualProvidedDetailsConnector,
  provideDetailsFactory: IndividualProvideDetailsFactory,
  personReferenceGenerator: PersonReferenceGenerator
)(using ec: ExecutionContext)
extends RequestAwareLogging:

  def create(
    individualName: IndividualName,
    isPersonOfControl: Boolean,
    riskingCaseReference: RiskingCaseReference
  )(using request: RequestHeader): Future[IndividualProvidedDetails] = {
    generateNewPersonReference().map(personReference =>
      logger.info(s"creating provided details for individual with riskingCaseReference:[${riskingCaseReference.value}] ")
      provideDetailsFactory.create(
        riskingCaseReference,
        personReference,
        individualName,
        isPersonOfControl
      )
    )
  }

  def upsertForAgent(individualProvidedDetails: IndividualProvidedDetails)(using request: RequestHeader): Future[Unit] =
    logger.debug(s"Upserting providedDetails for user:[${individualProvidedDetails._id}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference}]")
    individualProvideDetailsConnector
      .upsert(individualProvidedDetails)

  def upsert(individualProvidedDetails: IndividualProvidedDetails)(using request: RequestHeader): Future[Unit] =
    logger.debug(s"Upserting providedDetails for user:[${individualProvidedDetails._id}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference}]")
    individualProvideDetailsConnector
      .upsertForIndividual(individualProvidedDetails)

  def upsert(listOfIndividualProvidedDetails: List[IndividualProvidedDetails])(using request: RequestHeader): Future[Unit] =
    logger.debug(s"Upserting providedDetails for ${listOfIndividualProvidedDetails.size} individuals")
    val upsertFutures: List[Future[Unit]] = listOfIndividualProvidedDetails.map: individualProvidedDetails =>
      logger.debug(s"Upserting new version of providedDetails for user:[${individualProvidedDetails._id}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference}]")
      individualProvideDetailsConnector.upsert(individualProvidedDetails)
    Future.sequence(upsertFutures).map: _ =>
      ()

  def findById(individualProvidedDetailsId: IndividualProvidedDetailsId)(using
    RequestHeader
  ): Future[Option[IndividualProvidedDetails]] = individualProvideDetailsConnector
    .findById(individualProvidedDetailsId)

  def delete(individualProvidedDetailsId: IndividualProvidedDetailsId)(using
    request: RequestHeader
  ): Future[Unit] =
    logger.debug(s"Deleting providedDetails for user:[${individualProvidedDetailsId.value}]")
    individualProvideDetailsConnector
      .delete(individualProvidedDetailsId)

  // for use by agents when building lists of individuals
  def findAllKeyIndividualsByRiskingCaseReference(riskingCaseReference: RiskingCaseReference)(using
    request: RequestHeader
  ): Future[List[IndividualProvidedDetails]] = findAllByRiskingCaseReference(riskingCaseReference).map(_.filter(_.isPersonOfControl))

  def findAllOtherRelevantIndividualsByRiskingCaseReference(riskingCaseReference: RiskingCaseReference)(using
    request: RequestHeader
  ): Future[List[IndividualProvidedDetails]] = findAllByRiskingCaseReference(riskingCaseReference).map(_.filterNot(_.isPersonOfControl))

  def findAllByRiskingCaseReference(riskingCaseReference: RiskingCaseReference)(using
    request: RequestHeader
  ): Future[List[IndividualProvidedDetails]] = individualProvideDetailsConnector.findAllForMatching(riskingCaseReference)

  //  for use by individuals when matching with an application - requires individual auth
  def findAllForMatchingWithApplication(riskingCaseReference: RiskingCaseReference)(using request: RequestHeader): Future[List[IndividualProvidedDetails]] =
    individualProvideDetailsConnector.findAllForMatching(riskingCaseReference)

  def markLinkSent(individualProvidedDetailsList: List[IndividualProvidedDetails])(using request: RequestHeader): Future[Unit] = {
    // we only want to mark the link sent for provided details that have been precreated
    val upsertFutures: List[Future[Unit]] = individualProvidedDetailsList
      .filter(_.isPrecreated).map: individualProvidedDetails =>
        logger.debug(s"Marking link sent for providedDetails for user:[${individualProvidedDetails._id}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference}]")
        individualProvideDetailsConnector.upsert(
          individualProvidedDetails.copy(providedDetailsState = ProvidedDetailsState.AccessConfirmed)
        )

    Future.sequence(upsertFutures).map: _ =>
      ()
  }

  /** Claims a provided-details record for the signed-in user after an automatic match via citizen details.
    *
    * Takes the nino and the citizen details as plain values, not Options: this claim only happens when both exist, because the match itself was made from the
    * citizen-details record that was looked up by that nino. Callers without them are sent down the manual name-matching path instead. Stores the nino from
    * auth, and the date of birth and SA UTR from citizen details.
    */
  def claimMatchedByCitizenDetails(
    individualProvidedDetails: IndividualProvidedDetails,
    internalUserId: InternalUserId,
    nino: Nino,
    citizenDetails: CitizenDetails
  )(using request: RequestHeader): Future[Unit] = {
    logger.debug(s"Claiming IndividualProvidedDetails for user:[${internalUserId.value}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference.value}]")
    individualProvideDetailsConnector
      .upsertForIndividual(
        individualProvidedDetails
          .modify(_.internalUserId)
          .setTo(Some(internalUserId))
          .modify(_.individualNino)
          .setTo(Some(FromAuth(nino)))
          .modify(_.individualDateOfBirth)
          .setTo(citizenDetails.dateOfBirth.map(IndividualDateOfBirth.FromCitizensDetails(_)))
          .modify(_.individualSaUtr)
          .setTo(citizenDetails.saUtr.map(IndividualSaUtr.FromCitizenDetails(_)))
          .modify(_.providedDetailsState)
          .setTo(ProvidedDetailsState.Started)
      )
  }

  /** Claims a provided-details record for the signed-in user after a manual match by name.
    *
    * Here the nino and the citizen details really can be missing: some users sign in without a nino, and an SCR user has a nino but no citizen-details record.
    * Whatever is available gets stored.
    */
  def claimMatchedByName(
    individualProvidedDetails: IndividualProvidedDetails,
    internalUserId: InternalUserId,
    maybeNino: Option[Nino],
    citizenDetails: Option[CitizenDetails]
  )(using request: RequestHeader): Future[Unit] = {
    logger.debug(s"Claiming IndividualProvidedDetails for user:[${internalUserId.value}] and riskingCaseReference:[${individualProvidedDetails.riskingCaseReference.value}]")
    individualProvideDetailsConnector
      .upsertForIndividual(
        individualProvidedDetails
          .modify(_.internalUserId)
          .setTo(Some(internalUserId))
          .modify(_.individualNino)
          .setTo(maybeNino.map(FromAuth(_)))
          .modify(_.individualDateOfBirth)
          .setTo(citizenDetails.flatMap(_.dateOfBirth.map(IndividualDateOfBirth.FromCitizensDetails(_))))
          .modify(_.individualSaUtr)
          .setTo(citizenDetails.flatMap(_.saUtr.map(IndividualSaUtr.FromCitizenDetails(_))))
          .modify(_.providedDetailsState)
          .setTo(ProvidedDetailsState.Started)
      )
  }

  @SuppressWarnings(Array("org.wartremover.warts.Recursion"))
  def generateNewPersonReference()(using RequestHeader): Future[PersonReference] =
    val reference = personReferenceGenerator.generatePersonReference()
    individualProvideDetailsConnector.findByPersonReference(reference).flatMap:
      case Some(_) => generateNewPersonReference()
      case None => Future.successful(reference)
