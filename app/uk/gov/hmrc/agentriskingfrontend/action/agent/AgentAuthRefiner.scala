/*
 * Copyright 2026 HM Revenue & Customs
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

package uk.gov.hmrc.agentriskingfrontend.action.agent

import com.google.inject.Inject
import com.google.inject.Singleton
import play.api.mvc.*
import play.api.mvc.Results.*
import sttp.model.Uri.UriContext
import uk.gov.hmrc.agentriskingfrontend.action.RequestWithDataCt
import uk.gov.hmrc.agentriskingfrontend.config.AppConfig
import uk.gov.hmrc.agentriskingfrontend.shared.Arn
import uk.gov.hmrc.agentriskingfrontend.shared.InternalUserId
import uk.gov.hmrc.agentriskingfrontend.util.Errors
import uk.gov.hmrc.agentriskingfrontend.util.RequestAwareLogging
import uk.gov.hmrc.agentriskingfrontend.util.RequestSupport.hc
import uk.gov.hmrc.agentriskingfrontend.util.UniqueTuple.AbsentIn
import uk.gov.hmrc.agentriskingfrontend.views.ErrorResults
import uk.gov.hmrc.auth.core.*
import uk.gov.hmrc.auth.core.AuthProvider.GovernmentGateway
import uk.gov.hmrc.auth.core.authorise.Predicate
import uk.gov.hmrc.auth.core.retrieve.*
import uk.gov.hmrc.auth.core.retrieve.v2.Retrievals

import scala.annotation.nowarn
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class AgentAuthRefiner @Inject() (
  af: AuthorisedFunctions,
  errorResults: ErrorResults,
  appConfig: AppConfig
)(using ExecutionContext)
extends RequestAwareLogging:

  def refine[
    ContentType,
    Data <: Tuple
  ](
    request: RequestWithDataCt[ContentType, Data]
  )(
    using
    Arn AbsentIn Data,
    Credentials AbsentIn Data,
    InternalUserId AbsentIn Data
  ): Future[Either[Result, RequestWithDataCt[
    ContentType,
    InternalUserId *: Credentials *: Arn *: Data
  ]]] =
    given RequestWithDataCt[ContentType, Data] = request
    af.authorised(
      AuthProviders(GovernmentGateway)
        and AffinityGroup.Agent
    ).retrieve(
      Retrievals.allEnrolments
        and Retrievals.credentialRole
        and Retrievals.internalId
        and Retrievals.credentials
    ).apply:
      case allEnrolments ~ credentialRole ~ maybeInternalId ~ maybeCredentials =>
        if isUnsupportedCredentialRole(credentialRole) then
          logger.info(s"Unauthorised because of 'UnsupportedCredentialRole'")
          Future.successful(Left(errorResults.wrongCredentialRole()))
        else if hmrcAsAgentEnrolmentAssignedToUser(allEnrolments).isDefined
        then
          val arn: Arn = Arn(
            hmrcAsAgentEnrolmentAssignedToUser(allEnrolments)
              .getOrElse(Errors.throwServerErrorException("Retrievals for HMRC-AS-AGENT enrolment is missing"))
              .getIdentifier("AgentReferenceNumber")
              .getOrElse(Errors.throwServerErrorException("Retrievals for AgentReferenceNumber is missing"))
              .value
          )
          val credentials: Credentials = maybeCredentials.getOrElse(Errors.throwServerErrorException("Retrievals for credentials is missing"))
          Future.successful(Right(
            request
              .add[Arn](arn)
              .add(credentials)
              .add(
                maybeInternalId
                  .map(InternalUserId.apply)
                  .getOrElse(Errors.throwServerErrorException("Retrievals for internalId is missing"))
              )
          ))
        else
          logger.info(s"Unauthorised because of 'MissingHmrcAsAgentEnrolment'")
          Future.successful(Left(errorResults.missingEnrolment()))
    .recoverWith:
      case _: NoActiveSession =>
        logger.info(s"Unauthorised because of 'NoActiveSession', redirecting to sign in page")
        Future.successful(Left(Redirect(
          url = appConfig.signInUri(uri"""${appConfig.thisFrontendBaseUrl + request.uri}""", AffinityGroup.Agent).toString()
        )))
      case e: UnsupportedAuthProvider =>
        logger.info(s"Unauthorised because of '${e.reason}', ${e.toString}")
        Future.successful(Left(
          errorResults.unauthorised(
            message = e.reason
          )
        ))
      case e: UnsupportedAffinityGroup =>
        logger.info(s"Unauthorised because of '${e.reason}', redirecting to the not agent login page")
        Future.successful(Left(
          errorResults.unsupportedAffinityGroupForAgents()
        ))
      case e: UnsupportedCredentialRole =>
        logger.info(s"Unauthorised because of '${e.reason}', ${e.toString}")
        Future.successful(Left(
          errorResults.unauthorised(
            message = e.reason
          )
        ))
      case e: AuthorisationException =>
        logger.info(s"Unauthorised because of '${e.reason}', ${e.toString}")
        Future.successful(Left(
          errorResults.unauthorised(
            message = e.toString
          )
        ))

  private def hmrcAsAgentEnrolmentAssignedToUser[A](allEnrolments: Enrolments): Option[Enrolment] = allEnrolments
    .getEnrolment(appConfig.hmrcAsAgentEnrolment.key)
    .filter(_.isActivated)

  private def isUnsupportedCredentialRole[A](maybeCredentialRole: Option[CredentialRole])(using request: RequestHeader) =
    @nowarn
    val supportedCredentialRoles: Set[CredentialRole] = Set(User, Admin)
    val credentialRole: CredentialRole = maybeCredentialRole.getOrElse(Errors.throwServerErrorException("Retrievals for CredentialRole is missing"))
    !supportedCredentialRoles.contains(credentialRole)

  @nowarn
  private val credentialRoleAdmin: Predicate = User.or(Admin) // Admin and User are equivalent, Admin is deprecated
