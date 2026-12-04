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

package uk.gov.hmrc.agentriskingfrontend.models

import uk.gov.hmrc.agentriskingbackend.shared.RiskingCase
import uk.gov.hmrc.agentriskingbackend.shared.RiskingCaseWithBusinessType
import uk.gov.hmrc.agentriskingbackend.shared.StateOfAgreement
import uk.gov.hmrc.agentriskingbackend.shared.UserRole
import uk.gov.hmrc.agentriskingbackend.shared.individual.IndividualProvidedDetails
import uk.gov.hmrc.agentriskingbackend.shared.individual.ProvidedDetailsState
import uk.gov.hmrc.agentriskingbackend.shared.lists.NumberOfIndividuals
import uk.gov.hmrc.agentriskingbackend.shared.util.SafeEquals.=!=
import uk.gov.hmrc.agentriskingbackend.shared.util.SafeEquals.===

extension (riskingCase: RiskingCaseWithBusinessType)

  def isSoleTraderOwner: Boolean =
    riskingCase match
      case a: RiskingCase.IsSoleTrader => a.userRole.contains(UserRole.Owner)
      case _: RiskingCase.IsNotSoleTrader => false

  def taskListStatus(existingList: List[IndividualProvidedDetails]): TaskListStatus =
    val amlsDetailsCompleted = riskingCase.amlsDetails.exists(_.isComplete)
    val agentDetailsIsComplete = riskingCase.agentDetails.exists(_.isComplete)
    val hmrcStandardForAgentsAgreed = riskingCase.hmrcStandardForAgentsAgreed === StateOfAgreement.Agreed

    def otherRelevantIndividualsComplete(existingList: List[IndividualProvidedDetails]): Boolean =
      riskingCase.hasOtherRelevantIndividuals match
        case Some(true) => existingList.exists(!_.isPersonOfControl)
        case Some(false) => true
        case None => false

    def listDetailsCompleted(existingList: List[IndividualProvidedDetails]): Boolean =
      riskingCase match
        case a: RiskingCase.IsUnincorporatedPartnership =>
          NumberOfIndividuals.isKeyIndividualListComplete(existingList.count(_.isPersonOfControl), a.numberOfIndividuals)
          && otherRelevantIndividualsComplete(existingList)
        case a: RiskingCase.IsIncorporated =>
          NumberOfIndividuals.isKeyIndividualListComplete(existingList.count(_.isPersonOfControl), a.numberOfIndividuals)
          && otherRelevantIndividualsComplete(existingList)
        case _: RiskingCase.IsSoleTrader => true // we skip the list building for sole traders

    val listProgressComplete =
      existingList.nonEmpty
        && listDetailsCompleted(existingList)
        && existingList.forall(_.hasFinished)

    /** List sharing is the act of the agent confirming everyone on the list has been provided access to the journey they need to complete. When agents submit
      * the form to confirm all of the individuals on the list have been provided access (e.g. shared the link) then each of the individual records status
      * changes from Precreated to AccessConfirmed, any status other than Precreated indicates access is confirmed.
      */
    val listSharingComplete =
      (existingList.nonEmpty || riskingCase.isSoleTraderOwner)
        && listDetailsCompleted(existingList)
        && existingList.forall(_.providedDetailsState =!= ProvidedDetailsState.Precreated)

    TaskListStatus(
      amlsDetails = TaskStatus(
        canStart = true, // AMLS details can be started at any time
        isComplete = amlsDetailsCompleted
      ),
      agentDetails = TaskStatus(
        canStart = true, // Agent details can be started at any time
        isComplete = agentDetailsIsComplete
      ),
      hmrcStandardForAgents = TaskStatus(
        canStart = true, // HMRC Standard for Agents can be started at any time
        isComplete = hmrcStandardForAgentsAgreed
      ),
      listDetails = TaskStatus(
        canStart = true, // List details can be started at any time
        isComplete = listDetailsCompleted(existingList)
      ),
      listShare = TaskStatus(
        canStart = listDetailsCompleted(existingList), // List sharing cannot be started until list details are completed
        isComplete = listSharingComplete
      ),
      listTracking = TaskStatus(
        canStart = listSharingComplete, // List tracking cannot be started until list share is complete
        isComplete = listProgressComplete
      ),
      declaration = TaskStatus(
        canStart =
          amlsDetailsCompleted
            && agentDetailsIsComplete
            && hmrcStandardForAgentsAgreed
            && listProgressComplete, // Declaration can be started only when all prior tasks are complete
        isComplete = false // Declaration is never "complete" until submission
      )
    )
