# Creating risking cases for Limited Liability Partnerships (LLP)

It is possible for a Business Partner Record (BPR) to have an `organisationType` of `LLP`. In this case, the agent-risking-frontend will create a `RiskingCaseForLLP` and post to the backend.

```mermaid
sequenceDiagram

title When a business partner record has an organisationType of LLP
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
FE-->>FE: reads BPR.organisationType == LLP
FE->>U: Render User Role question page
U->>FE: POST /agent-risking/user-role with userRole=Member | Authorised
FE->>BE: POST /agent-risking/risking-case inc RiskingCaseForLLP plus AgentUser.internalUserId
BE-->>FE: 200 OK with RiskingCaseForLLP
FE->>U: Render task list for LLP

```