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

import play.api.mvc.*
import play.api.mvc.Results.Redirect
import uk.gov.hmrc.agentriskingbackend.shared.Arn
import uk.gov.hmrc.agentriskingbackend.shared.BusinessPartnerRecordResponse
import uk.gov.hmrc.agentriskingbackend.shared.InternalUserId
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseSeed
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseState
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseWithBusinessType
import uk.gov.hmrc.agentriskingfrontend.action.ActionBuilders.refineFutureEither
import uk.gov.hmrc.agentriskingfrontend.action.ActionBuilders.refineUnion
import uk.gov.hmrc.agentriskingfrontend.action.ActionBuildersWithData
import uk.gov.hmrc.agentriskingfrontend.action.RequestWithDataCt
import uk.gov.hmrc.agentriskingfrontend.config.AppConfig
import uk.gov.hmrc.agentriskingfrontend.controllers.AppRoutes
import uk.gov.hmrc.agentriskingfrontend.services.agent.RiskingCaseService
import uk.gov.hmrc.agentriskingfrontend.services.BusinessPartnerRecordService
import uk.gov.hmrc.agentriskingbackend.shared.util.Errors.getOrThrowExpectedDataMissing
import uk.gov.hmrc.agentriskingbackend.shared.util.SafeEquals.===
import uk.gov.hmrc.agentriskingfrontend.util.RequestAwareLogging
import uk.gov.hmrc.auth.core.retrieve.Credentials

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext

object AgentActions:

  export uk.gov.hmrc.agentriskingfrontend.action.Actions.*

  type DataWithAuth = (InternalUserId, Credentials, Arn)
  type DataWithRiskingCase = RiskingCaseWithBusinessType *: DataWithAuth

@Singleton
class AgentActions @Inject() (
  defaultActionBuilder: DefaultActionBuilder,
  authorisedActionRefiner: AgentAuthRefiner,
  riskingCaseService: RiskingCaseService,
  businessPartnerRecordService: BusinessPartnerRecordService,
  appConfig: AppConfig
)(using ExecutionContext)
extends RequestAwareLogging:

  export ActionBuildersWithData.*
  export AgentActions.*

  val action: ActionBuilderWithData[EmptyTuple] = defaultActionBuilder
    .refineUnion(request => RequestWithDataCt.empty(request))

  val authorised: ActionBuilderWithData[DataWithAuth] = action
    .refineFutureEither(authorisedActionRefiner.refine)

  def getRiskingCaseInProgress: ActionBuilderWithData[DataWithRiskingCase] = authorised
    .refine:
      implicit request =>
        riskingCaseService.find().map:
          case Some(riskingCase) =>
            riskingCase match
              case riskingCaseWithBusinessType: RiskingCaseWithBusinessType => request.add[RiskingCaseWithBusinessType](riskingCaseWithBusinessType)
              case _: RiskingCaseSeed =>
                logger.info(
                  "[AgentActions.getRiskingCaseInProgress] Redirecting to capture business type as risking case found is not a RiskingCaseWithBusinessType."
                )
                Redirect(AppRoutes.agent.BusinessTypeController.show.url)
          case None =>
            logger.info("[AgentActions.getRiskingCaseInProgress] Redirecting to ASA dashboard because no risking case exists for the agent.")
            Redirect(appConfig.asaDashboardUrl)
    .ensure(
      condition = implicit request => request.get[RiskingCaseWithBusinessType].riskingCaseState === RiskingCaseState.Started,
      resultWhenConditionNotMet =
        implicit request =>
          logger.info(s"[AgentActions.getRiskingCaseInProgress] Redirecting to ASA dashboard because the risking case found is not in Started state. Status: ${request.get[RiskingCaseWithBusinessType].riskingCaseState}")
          Redirect(appConfig.asaDashboardUrl)
    )

  extension [Data <: Tuple](ab: ActionBuilderWithData[Data])

    inline def getBusinessPartnerRecord(using
      RiskingCaseWithBusinessType PresentIn Data,
      BusinessPartnerRecordResponse AbsentIn Data
    ): ActionBuilderWithData[BusinessPartnerRecordResponse *: Data] = ab.refine:
      implicit request =>
        businessPartnerRecordService
          .getBusinessPartnerRecord(request.get[RiskingCaseWithBusinessType].utr)
          .map(_.getOrThrowExpectedDataMissing(s"Business Partner Record for UTR ${request.get[RiskingCaseWithBusinessType].utr.value}"))
          .map(request.add)
