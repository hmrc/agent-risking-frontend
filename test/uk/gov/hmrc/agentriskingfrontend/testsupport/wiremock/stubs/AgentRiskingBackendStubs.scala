/*
 * Copyright 2025 HM Revenue & Customs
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

package uk.gov.hmrc.agentriskingfrontend.testsupport.wiremock.stubs

import com.github.tomakehurst.wiremock.client.WireMock as wm
import com.github.tomakehurst.wiremock.stubbing.StubMapping
import play.api.http.Status
import play.api.libs.json.Json
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCase
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseFormat.restFormat
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseReference
import uk.gov.hmrc.agentriskingbackend.shared.BusinessPartnerRecordResponse
import uk.gov.hmrc.agentriskingbackend.shared.Utr
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetails
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetailsFormat.restFormat
import uk.gov.hmrc.agentriskingfrontend.testsupport.wiremock.StubMaker

object AgentRiskingBackendStubs:

  def stubGetRiskingCase(riskingCase: RiskingCase): StubMapping = StubMaker.make(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo("/agent-risking-backend/risking-case"),
    responseStatus = 200,
    responseBody = Json.toJson(riskingCase).toString
  )

  def stubGetRiskingCaseNoContent(): StubMapping = StubMaker.make(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo("/agent-risking-backend/risking-case"),
    responseStatus = Status.NO_CONTENT,
    responseBody = ""
  )

  def verifyGetRiskingCase(count: Int = 1): Unit = StubMaker.verify(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo("/agent-risking-backend/risking-case"),
    count = count
  )

  def stubGetBusinessPartnerRecord(
    utr: Utr,
    responseBody: BusinessPartnerRecordResponse
  ): StubMapping = StubMaker.make(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlMatching(s"/agent-risking-backend/business-partner-record/utr/${utr.value}"),
    responseStatus = Status.OK,
    responseBody = Json.toJson(responseBody).toString()
  )

  def verifyGetBusinessPartnerRecord(
    utr: Utr,
    count: Int = 1
  ): Unit = StubMaker.verify(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo(s"/agent-risking-backend/business-partner-record/utr/${utr.value}"),
    count = count
  )

  def stubFindIndividualsForMatching(
    riskingCaseReference: RiskingCaseReference,
    individuals: List[IndividualProvidedDetails] = List.empty
  ): StubMapping = StubMaker.make(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo(s"/agent-risking-backend/individual-provided-details/for-matching-risking-case/${riskingCaseReference.value}"),
    responseStatus = 200,
    responseBody = Json.toJson(individuals).toString
  )

  def verifyFindIndividualsForMatching(
    riskingCaseReference: RiskingCaseReference,
    count: Int = 1
  ): Unit = StubMaker.verify(
    httpMethod = StubMaker.HttpMethod.GET,
    urlPattern = wm.urlPathEqualTo(s"/agent-risking-backend/individual-provided-details/for-matching-risking-case/${riskingCaseReference.value}"),
    count = count
  )
