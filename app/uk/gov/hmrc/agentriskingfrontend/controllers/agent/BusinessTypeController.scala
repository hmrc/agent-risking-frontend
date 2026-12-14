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

import play.api.data.Form
import play.api.mvc.Action
import play.api.mvc.AnyContent
import play.api.mvc.MessagesControllerComponents
import uk.gov.hmrc.agentriskingfrontend.action.agent.AgentActions
import uk.gov.hmrc.agentriskingfrontend.controllers.agent.FrontendController
import uk.gov.hmrc.agentriskingfrontend.forms.agent.BusinessTypeSessionForm
import uk.gov.hmrc.agentriskingfrontend.models.BusinessTypeAnswer
import uk.gov.hmrc.agentriskingfrontend.views.html.agent.BusinessTypePage

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BusinessTypeController @Inject() (
  mcc: MessagesControllerComponents,
  actions: AgentActions,
  businessTypePage: BusinessTypePage
)
extends FrontendController(mcc, actions):

  private val baseAction: ActionBuilderWithData[EmptyTuple] = action

  def show: Action[AnyContent] = baseAction:
    implicit request =>
      val form: Form[BusinessTypeAnswer] = BusinessTypeSessionForm.form
      Ok(businessTypePage(form))
