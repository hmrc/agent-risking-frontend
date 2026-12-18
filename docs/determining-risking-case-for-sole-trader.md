```mermaid
sequenceDiagram

title When a business partner record is for an individual sole trader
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
FE-->>FE: Is BPR.isAnIndividual? (businessType = SoleTrader)
FE->>U: Render User Role question page
U->>FE: POST /agent-risking/user-role with userRole=Owner
FE->>BE: POST /agent-risking/risking-case with RiskingCaseForSoleTrader(userRole=Owner) plus AgentUser.internalUserId
BE-->>FE: 200 OK with RiskingCaseForSoleTrader
FE->>U: Render task list for sole trader owner

```