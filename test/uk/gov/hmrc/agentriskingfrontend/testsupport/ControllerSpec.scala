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

package uk.gov.hmrc.agentriskingfrontend.testsupport

import play.api.libs.ws.WSResponse
import uk.gov.hmrc.agentriskingfrontend.repository.BusinessPartnerRecordSessionStore

class ControllerSpec
extends ISpec,
  WsHelper:

  export viewspecsupport.JsoupSupport.*
  export play.api.mvc.Call
  export play.api.http.Status

  object Constants:

    val EMPTY_STRING = ""
    val OTHER = "other"
    val COMPLETED = "Completed"
    val INCOMPLETE = "Incomplete"
    val CANNOT_START_YET = "Cannot start yet"

  /** Delete the BPR session record after each test to ensure tests are independent and don't interfere with each other.
    */
  val businessPartnerRecordSessionStore: BusinessPartnerRecordSessionStore = app.injector.instanceOf[BusinessPartnerRecordSessionStore]

  override def afterEach(): Unit =
    businessPartnerRecordSessionStore.delete().futureValue
    super.afterEach()
