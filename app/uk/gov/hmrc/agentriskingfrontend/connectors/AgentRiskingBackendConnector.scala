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

package uk.gov.hmrc.agentriskingfrontend.connectors

import uk.gov.hmrc.agentriskingfrontend.shared.*
import uk.gov.hmrc.agentriskingfrontend.shared.RiskingCase
import uk.gov.hmrc.agentriskingfrontend.config.AppConfig
import uk.gov.hmrc.http.client.HttpClientV2

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext

/** Connector to the companion backend microservice
  */
@Singleton
class AgentRiskingBackendConnector @Inject() (
  httpClient: HttpClientV2,
  appConfig: AppConfig
)(using
  ExecutionContext
)
extends Connector:

  def findRiskingCase()(using RequestHeader): Future[Option[RiskingCase]] =
    val url: URL = url"$baseUrl/risking-case"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[RiskingCase])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response,
              info = "findRiskingCase problem"
            )
      .andLogOnFailure(s"Failed to find Agent Risking Case")

  def upsertRiskingCase(riskingCase: RiskingCase)(using RequestHeader): Future[Unit] =
    val url: URL = url"$baseUrl/risking-case"
    httpClient
      .post(url)
      .withBody(Json.toJson(riskingCase))
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => ()
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "POST",
              url = url,
              status = other,
              response = response,
              info = "upsertRiskingCase problem"
            )
      .andLogOnFailure(s"Failed to upsert Agent Risking Case: ${riskingCase.riskingCaseId}")

  def findRiskingCase(linkId: LinkId)(using RequestHeader): Future[Option[RiskingCase]] =
    val url: URL = url"$baseUrl/risking-case/linkId/${linkId.value}"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[RiskingCase])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure(s"Failed to find Risking Case by link-id: $linkId")

  def findRiskingCase(riskingCaseId: RiskingCaseId)(using RequestHeader): Future[Option[RiskingCase]] =
    val url: URL = url"$baseUrl/risking-case/by-risking-case-id/${riskingCaseId.value}"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[RiskingCase])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure(s"Failed to find Risking Case by riskingCaseId: $riskingCaseId")

  def findRiskingCase(riskingCaseReference: RiskingCaseReference)(using RequestHeader): Future[Option[RiskingCase]] =
    val url: URL = url"$baseUrl/risking-case/by-risking-case-reference/${riskingCaseReference.value}"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[RiskingCase])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure(s"Failed to find Risking Case by riskingCaseReference: $riskingCaseReference")

  def getBusinessPartnerRecord(utr: Utr)(using RequestHeader): Future[Option[BusinessPartnerRecordResponse]] =
    val url: URL = url"$baseUrl/business-partner-record/utr/${utr.value}"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[BusinessPartnerRecordResponse])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure(s"Failed to get business partner record")

  def getBusinessPartnerRecordForIndividuals(utr: Utr)(using RequestHeader): Future[Option[BusinessPartnerRecordResponse]] =
    val url: URL = url"$baseUrl/business-partner-record-for-individuals/utr/${utr.value}"
    httpClient
      .get(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.OK => Some(response.json.as[BusinessPartnerRecordResponse])
          case Status.NO_CONTENT => None
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "GET",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure(s"Failed to get business partner record")

  def deleteRiskingCase()(using RequestHeader): Future[Unit] =
    val url: URL = url"$baseUrl/risking-case"
    httpClient
      .delete(url)
      .execute[HttpResponse]
      .map: response =>
        response.status match
          case Status.NO_CONTENT => ()
          case other =>
            Errors.throwUpstreamErrorResponse(
              httpMethod = "DELETE",
              url = url,
              status = other,
              response = response
            )
      .andLogOnFailure("Failed to delete user's Risking Case")

  private val baseUrl: String = appConfig.agentRiskingBackendBaseUrl + "/agent-risking"
