# Creating risking cases for non-incorporated partnerships

In the diagram below we can swap GeneralPartnership for ScottishPartnership and follow the same sequence.

```mermaid
sequenceDiagram

title When a business partner record has organisationType of Partnership or Not Specified
autonumber

actor U as Agent User (Browser)
participant FE as agent-risking-frontend
participant BE as agent-risking-backend
participant HIP as hip

U->>FE: GET /agent-risking/start 
FE->>BE: GET /agent-risking/risking-case
BE-->>FE: 200 OK with RiskingCaseSeed
FE->>BE: GET /business-partner-record/utr/${riskingCaseSeed.utr}
BE->>HIP: GET /business-partner-record/utr/${riskingCaseSeed.utr}
HIP-->>BE: 200 OK with BusinessPartnerRecord
BE-->>FE: 200 OK with BusinessPartnerRecord
FE-->>FE: Is BPR.organisationType == Partnership or Not Specified
FE->>U: Render Business Type question page
U->>FE: POST /agent-risking/select-business-type with businessType=GeneralPartnership
FE->>U: Render User Role question page
U->>FE: POST /agent-risking/user-role with userRole=Partner | Authorised
FE->>BE: POST /agent-risking/risking-case with RiskingCaseForGeneralPartnership plus AgentUser.internalUserId
BE-->>FE: 200 OK with RiskingCaseForGeneralPartnership
FE->>U: Render task list for general partnership

```