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

package uk.gov.hmrc.agentriskingfrontend.testsupport.testdata

import uk.gov.hmrc.agentriskingbackend.shared.testdata.TestOnlyData
import uk.gov.hmrc.agentriskingbackend.shared.BusinessType
import uk.gov.hmrc.agentriskingbackend.shared.BusinessType.SoleTrader
import uk.gov.hmrc.agentriskingbackend.shared.BusinessType.IsNotSoleTrader
import uk.gov.hmrc.agentriskingbackend.shared.BusinessPartnerRecordResponse
import uk.gov.hmrc.agentriskingbackend.shared.BusinessType.LimitedCompany
import uk.gov.hmrc.agentriskingbackend.shared.BusinessType.Partnership
import uk.gov.hmrc.agentriskingbackend.shared.DesBusinessAddress
import uk.gov.hmrc.agentriskingbackend.shared.lists.IndividualName

object TdAll:
  val tdAll: TdAll = new TdAll {}

/** Test Data (Td) composition trait that combines All available test data instances.
  *
  * Implemented as composable traits to allow flexible customization of test data. For example:
  *
  * {{{
  * val td = new TdAll {
  *   override val saUtr: SaUtr = SaUtr("666667777")
  * }
  *
  * td.
  * }}}
  *
  * This allows reusing default test data while overriding specific values as needed.
  */
trait TdAll
extends TestOnlyData,
  TdUpload,
  TdRiskingCaseTime,
  TdRiskingCaseSeed,
  TdRiskingCaseWithBusinessType,
  TdRequest:

  object testData

  def agencyNameBase = "ABC Accounting"

  object TdAgencyName:

    val limitedCompany = s"$agencyNameBase LC"
    val limitedPartnership = s"$agencyNameBase LP"
    val llp = s"$agencyNameBase LLP"
    val scottishLimitedPartnership = s"$agencyNameBase SLP"
    val scottishPartnership = s"$agencyNameBase SP"
    val generalPartnership = s"$agencyNameBase GP"
    val soleTrader = s"$agencyNameBase ST"

    def getAgencyName(businessType: BusinessType): String =
      businessType match
        case LimitedCompany => limitedCompany
        case Partnership.LimitedPartnership => limitedPartnership
        case Partnership.LimitedLiabilityPartnership => llp
        case Partnership.ScottishLimitedPartnership => scottishLimitedPartnership
        case Partnership.ScottishPartnership => scottishPartnership
        case Partnership.GeneralPartnership => generalPartnership
        case SoleTrader => soleTrader

  def individualName: IndividualName = IndividualName("John Doe")

  def bprPrimaryTelephoneNumber: String = "(+44) 78714743399"

  def bprEmailAddress: String = "bpr@example.com"

  def bprRegisteredAddress: DesBusinessAddress = DesBusinessAddress(
    addressLine1 = "Registered Line 1",
    addressLine2 = Some("Registered Line 2"),
    addressLine3 = None,
    addressLine4 = None,
    postalCode = Some("AB1 2CD"),
    countryCode = "GB"
  )

  def getBusinessPartnerRecordResponse(businessType: BusinessType): BusinessPartnerRecordResponse =
    businessType match
      case SoleTrader =>
        BusinessPartnerRecordResponse(
          organisationName = None,
          agentReferenceNumber = None,
          individualName = Some(individualName.value),
          address = bprRegisteredAddress,
          primaryPhoneNumber = Some(bprPrimaryTelephoneNumber),
          emailAddress = Some(bprEmailAddress),
          isAnAsaAgent = false
        )
      case _: IsNotSoleTrader =>
        BusinessPartnerRecordResponse(
          organisationName = Some(TdAgencyName.getAgencyName(businessType)),
          agentReferenceNumber = None,
          individualName = None,
          address = bprRegisteredAddress,
          primaryPhoneNumber = Some(bprPrimaryTelephoneNumber),
          emailAddress = Some(bprEmailAddress),
          isAnAsaAgent = false
        )
