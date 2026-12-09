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

package uk.gov.hmrc.agentriskingfrontend.services

import play.api.mvc.RequestHeader
import uk.gov.hmrc.agentriskingbackend.shared.BusinessPartnerRecordResponse
import uk.gov.hmrc.agentriskingbackend.shared.Utr
import uk.gov.hmrc.agentriskingfrontend.connectors.AgentRiskingBackendConnector
import uk.gov.hmrc.agentriskingfrontend.repository.BusinessPartnerRecordSessionStore
import uk.gov.hmrc.agentriskingfrontend.util.RequestAwareLogging

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@Singleton
class BusinessPartnerRecordService @Inject() (
  agentRiskingBackendConnector: AgentRiskingBackendConnector,
  businessPartnerRecordSessionStore: BusinessPartnerRecordSessionStore
)(using ExecutionContext)
extends RequestAwareLogging:

  def getBusinessPartnerRecord(utr: Utr)(using request: RequestHeader): Future[Option[BusinessPartnerRecordResponse]] =
    businessPartnerRecordSessionStore.find().flatMap:
      case Some(bpr) => Future.successful(Some(bpr))
      case _ =>
        agentRiskingBackendConnector.getBusinessPartnerRecord(utr).flatMap:
          case Some(bpr) => businessPartnerRecordSessionStore.upsert(bpr).map(_ => Some(bpr))
          case None => Future.successful(None)

  // for use in individual journeys where we want to surface the entity name from the BPR that matches the utr provided
  // by the user in the application
  def getBusinessPartnerRecordForIndividuals(utr: Utr)(using request: RequestHeader): Future[Option[BusinessPartnerRecordResponse]] =
    businessPartnerRecordSessionStore.find().flatMap:
      case Some(bpr) => Future.successful(Some(bpr))
      case _ =>
        agentRiskingBackendConnector.getBusinessPartnerRecordForIndividuals(utr).flatMap:
          case Some(bpr) => businessPartnerRecordSessionStore.upsert(bpr).map(_ => Some(bpr))
          case None => Future.successful(None)
