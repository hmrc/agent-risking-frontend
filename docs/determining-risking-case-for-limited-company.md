# Creating risking cases for incorporated entities

In the diagram below we can swap LimitedCompany for any of:

- LimitedPartnership
- ScottishLimitedPartnership

and follow the same sequence, the only other incorporated type is LimitedLiabilityPartnership which is handled in a separate diagram given the possibility of direct identification from BPR.

```mermaid
sequenceDiagram

title When a business partner record has organisationType of CorporateBody or Not Specified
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
FE-->>FE: Is BPR.organisationType == CorporateBody or Not Specified
FE->>U: Render Business Type question page
U->>FE: POST /agent-risking/select-business-type with businessType=LimitedCompany
FE->>U: Render User Role question page
U->>FE: POST /agent-risking/user-role with userRole=Director | Authorised
FE->>BE: POST /agent-risking/risking-case with RiskingCaseForLimitedCompany plus AgentUser.internalUserId
BE-->>FE: 200 OK with RiskingCaseForLimitedCompany
FE->>U: Render task list for limited company

```