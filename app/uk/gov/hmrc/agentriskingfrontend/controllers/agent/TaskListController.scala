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

package uk.gov.hmrc.agentriskingfrontend.controllers.agent

import play.api.mvc.Action
import play.api.mvc.AnyContent
import play.api.mvc.MessagesControllerComponents
import uk.gov.hmrc.agentriskingbackend.shared.BusinessPartnerRecordResponse
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseWithBusinessType
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetails
import uk.gov.hmrc.agentriskingfrontend.action.agent.AgentActions
import uk.gov.hmrc.agentriskingfrontend.models.taskListStatus
import uk.gov.hmrc.agentriskingfrontend.services.individual.IndividualProvideDetailsService
import uk.gov.hmrc.agentriskingfrontend.views.html.agent.TaskListPage

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskListController @Inject() (
  mcc: MessagesControllerComponents,
  actions: AgentActions,
  taskListPage: TaskListPage,
  individualProvideDetailsService: IndividualProvideDetailsService
)
extends FrontendController(mcc, actions):

  def show: Action[AnyContent] = actions
    .getRiskingCaseInProgress
    .refine(implicit request =>
      val riskingCase: RiskingCaseWithBusinessType = request.get
      individualProvideDetailsService.findAllByRiskingCaseReference(riskingCase.riskingCaseReference).map: individualsList =>
        request.add[List[IndividualProvidedDetails]](individualsList)
    )
    .getBusinessPartnerRecord:
      implicit request =>
        val riskingCase: RiskingCaseWithBusinessType = request.get
        Ok(taskListPage(
          taskListStatus = riskingCase.taskListStatus(existingList = request.get[List[IndividualProvidedDetails]]),
          entityName = request.get[BusinessPartnerRecordResponse].getEntityName,
          riskingCase = riskingCase
        ))
