```mermaid
sequenceDiagram

title When Business Type has been determined
autonumber

actor U as Agent User (Browser)
participant FE as agent-risking-frontend
participant BE as agent-risking-backend

U->>FE: GET /agent-risking/start 
FE->>BE: GET /agent-risking/risking-case
BE-->>FE: 200 OK with RiskingCaseWithBusinessType
FE->>U: Render task list for business type
```
