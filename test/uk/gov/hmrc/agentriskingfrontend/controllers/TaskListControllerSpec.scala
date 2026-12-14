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

package uk.gov.hmrc.agentriskingfrontend.controllers

import play.api.libs.ws.DefaultBodyReadables.*
import play.api.libs.ws.WSResponse
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseForLlp
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseSeed
import uk.gov.hmrc.agentriskingfrontend.testsupport.ControllerSpec
import uk.gov.hmrc.agentriskingfrontend.testsupport.wiremock.stubs.AgentRiskingBackendStubs
import uk.gov.hmrc.agentriskingfrontend.testsupport.wiremock.stubs.AuthStubs

class TaskListControllerSpec
extends ControllerSpec:

  val taskListPath = "/agent-update-information/agent/task-list"

  object AgentRiskingCase:

    val forLlp: RiskingCaseForLlp = tdAll.riskingCaseLlp.afterStarted
    val withoutBusinessType: RiskingCaseSeed = tdAll.riskingCaseSeed.afterStarted

  s"GET ${taskListPath} when a RiskingCaseWithBusinessType exists should return 200 and render the task list" in:
    AuthStubs.stubAuthorise()
    AgentRiskingBackendStubs.stubGetRiskingCase(AgentRiskingCase.forLlp)
    AgentRiskingBackendStubs.stubGetBusinessPartnerRecord(
      utr = AgentRiskingCase.forLlp.utr,
      responseBody = tdAll.getBusinessPartnerRecordResponse(
        businessType = AgentRiskingCase.forLlp.businessType
      )
    )
    AgentRiskingBackendStubs.stubFindIndividualsForMatching(
      riskingCaseReference = AgentRiskingCase.forLlp.riskingCaseReference,
      individuals = List.empty
    )
    val response: WSResponse = get(taskListPath)
    response.status shouldBe Status.OK
    val doc = response.parseBodyAsJsoupDocument
    doc.title() shouldBe "Add information for ABC Accounting LLP - Update agent services account - GOV.UK"
    AgentRiskingBackendStubs.verifyGetRiskingCase()
    AgentRiskingBackendStubs.verifyFindIndividualsForMatching(AgentRiskingCase.forLlp.riskingCaseReference)
    AgentRiskingBackendStubs.verifyGetBusinessPartnerRecord(
      utr = AgentRiskingCase.forLlp.utr
    )
    AuthStubs.verifyAuthorise()

  s"GET ${taskListPath} when a RiskingCaseSeed exists should redirect to capture business type" in:
    AuthStubs.stubAuthorise()
    AgentRiskingBackendStubs.stubGetRiskingCase(AgentRiskingCase.withoutBusinessType)
    val response: WSResponse = get(taskListPath)
    response.status shouldBe Status.SEE_OTHER
    response.header(
      "Location"
    ).value shouldBe AppRoutes.agent.BusinessTypeController.show.url
    response.body[String] shouldBe ""
    AgentRiskingBackendStubs.verifyGetRiskingCase()
    AuthStubs.verifyAuthorise()

  s"GET ${taskListPath} when no RiskingCase exists should redirect to the Agent Services Account homepage" in:
    AuthStubs.stubAuthorise()
    AgentRiskingBackendStubs.stubGetRiskingCaseNoContent()
    val response: WSResponse = get(taskListPath)
    response.status shouldBe Status.SEE_OTHER
    response.header(
      "Location"
    ).value shouldBe "http://localhost:9401/agent-services-account/home"
    response.body[String] shouldBe ""
    AgentRiskingBackendStubs.verifyGetRiskingCase()
    AuthStubs.verifyAuthorise()
