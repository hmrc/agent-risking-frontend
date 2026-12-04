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

package uk.gov.hmrc.agentriskingfrontend.services.agent

import play.api.mvc.RequestHeader
import uk.gov.hmrc.agentriskingbackend.shared.LinkId
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCase
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseReference
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseWithBusinessType
import uk.gov.hmrc.agentriskingfrontend.connectors.AgentRiskingBackendConnector
import uk.gov.hmrc.agentriskingfrontend.util.RequestAwareLogging

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.Future

@Singleton
class RiskingCaseService @Inject() (
  agentRiskingBackendConnector: AgentRiskingBackendConnector
)
extends RequestAwareLogging:

  def find()(using request: RequestHeader): Future[Option[RiskingCase]] = agentRiskingBackendConnector
    .findRiskingCase()

  def find(linkId: LinkId)(using request: RequestHeader): Future[Option[RiskingCase]] = agentRiskingBackendConnector.findRiskingCase(linkId)

  def find(
    riskingCaseReference: RiskingCaseReference
  )(using RequestHeader): Future[Option[RiskingCase]] = agentRiskingBackendConnector.findRiskingCase(riskingCaseReference)

  inline def upsert(
    riskingCase: RiskingCaseWithBusinessType
  )(using RequestHeader): Future[Unit] = agentRiskingBackendConnector.upsertRiskingCase(riskingCase)

  def deleteAndStartAgain()(using RequestHeader): Future[Unit] = agentRiskingBackendConnector.deleteRiskingCase()
