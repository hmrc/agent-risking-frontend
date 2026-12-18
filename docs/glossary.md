# Glossary

Domain terms used in the agent risking frontend documentation, in alphabetical order, explained in terms of the
code. See [Individuals on an application](individuals.md) for how they fit together.

## Agent

The signed-in admin user of a group with an ASA enrolment whose [internalUserId](#internaluserid) is stored on the `RiskingCase`. The frontend loads their risking case with
`AgentRiskingBackendConnector.findRiskingCaseForAgent()`, which calls the backend's `GET /risking-case`, looked up by internal user
id. How they relate to the business is `RiskingCase.userRole`.

## ARN

This is an acronym, it stands for Agent Reference Number, the unique identifier of an agent group.

It is stored as the value on an [ASA](#ASA) enrolment.

## ASA

This acronym stands for Agent Services Account, the HMRC service that agents use to manage their clients. 

The agent's ASA enrolment key is `HMRC-AS-AGENT`. 

The agent's [ARN](#ARN) is stored on the `RiskingCase`.

## Business type

[`BusinessType`](app/uk/gov/hmrc/agentriskingbackend/shared/BusinessType.scala), stored as
`RiskingCase.businessType`, and also expressed by which `RiskingCase` case class is used. For creating
individuals, the code groups the case classes with type aliases in the `RiskingCase` companion: `IsSoleTrader`,
`IsIncorporated` and `IsRiskingCaseForDeclaringNumberOfKeyIndividuals`. `BusinessType.Partnership` is not the same
grouping: it includes LLPs and limited partnerships, which count as [incorporated businesses](#incorporated-business)
here.

## Companies House officer

A [`CompaniesHouseOfficer`](app/uk/gov/hmrc/agentriskingbackend/shared/companieshouse/CompaniesHouseOfficer.scala) kept by
`CompaniesHouseService.getActiveOfficers`: not resigned (`resignedOn` is empty), a natural person (`identification` is
empty), and in one of the roles `getCompaniesHouseOfficerRole` returns for the [business type](#business-type)
([`CompaniesHouseOfficerRole`](app/uk/gov/hmrc/agentriskingbackend/shared/companieshouse/CompaniesHouseOfficerRole.scala)):

- Limited company: `Director`, `NomineeDirector`.
- LLP: `LlpMember`, `LlpDesignatedMember`.
- Limited partnership, Scottish limited partnership: `GeneralPartnerLimitedPartnership`,
  `LimitedPartnerLimitedPartnership`.

Their normalised names become `individualName` on [key individual](#key-individual) records. Names that fail
`NameValidator.isValid` are skipped.

## Incorporated business

A `RiskingCase.IsIncorporated`: `RiskingCaseForLimitedCompany`, `RiskingCaseForLlp`,
`RiskingCaseForLimitedPartnership` or `RiskingCaseForScottishLimitedPartnership`. Its `numberOfIndividuals` is an
`Option[NumberOfCompaniesHouseOfficers]`, and its [key individuals](#key-individual) come from [Companies House
officers](#companies-house-officer).

## InternalUserId

All credentials used for signing in to the frontends have an [internalUserId](#internaluserid). When an agent accesses the frontend, 
that [internalUserId](#internaluserid) from their credentials is stored on the `RiskingCase` to tether the [agent](#agent) to that `RiskingCase`. 
Whenever a different admin user of the same agent group signs in, they will not be able to access the same `RiskingCase` 
because they have a different [internalUserId](#internaluserid).

Individuals also have an [internalUserId](#internaluserid) when they sign in to provide their details, that is stored on their `IndividualProvidedDetails` 
record. The [internalUserId](#internaluserid) is used to look up the `IndividualProvidedDetails` record in the backend, and determines 
whether the signed-in user is allowed to access it.

## Key individual

An [`IndividualProvidedDetails`](app/uk/gov/hmrc/agentriskingbackend/shared/individual/IndividualProvidedDetails.scala)
record with `isPersonOfControl = true`. It stands for a person who runs the business: the [sole trader owner](#owner), a
[Companies House officer](#companies-house-officer), or a [partner](#partner). How many there should be is
`RiskingCase.numberOfIndividuals`.

## Link

The URL `/agent-risking/provide-details/start/:linkId`
([`StartController`](app/uk/gov/hmrc/agentriskingfrontend/controllers/individual/StartController.scala)), where
`linkId` is `RiskingCase.linkId`. Every individual on the risking case gets the same link. When the
[agent](#agent) confirms they shared it,
[`LinkController`](app/uk/gov/hmrc/agentriskingfrontend/controllers/agent/listdetails/link/LinkController.scala)
moves every `Precreated` record to `AccessConfirmed`.

## Other relevant individual

An [`IndividualProvidedDetails`](app/uk/gov/hmrc/agentriskingbackend/shared/individual/IndividualProvidedDetails.scala)
record with `isPersonOfControl = false`. It stands for anyone else involved in the business's tax matters who is not a
[key individual](#key-individual). Whether there are any is `RiskingCase.hasOtherRelevantIndividuals`. [Sole
traders](#sole-trader) don't have them.

## Owner

`UserRole.Owner` in `RiskingCase.userRole`, only possible for a [sole trader](#sole-trader)
(`RiskingCaseForSoleTrader.isOwner`). The [agent](#agent) and the [sole trader](#sole-trader)'s single [key
individual](#key-individual) are the same person, so
[`ProveIdentityController`](app/uk/gov/hmrc/agentriskingfrontend/controllers/agent/listdetails/soletrader/ProveIdentityController.scala)
fills that `IndividualProvidedDetails` record from the application and no [link](#link) is shared.

## Partner

A [key individual](#key-individual) of a [partnership](#partnership): an `IndividualProvidedDetails` record with
`isPersonOfControl = true` on an `IsAgentApplicationForDeclaringNumberOfKeyIndividuals` application, typed in by the
[agent](#agent) in `EnterKeyIndividualController`. Only people with the title "partner" count, not partner
organisations. For limited partnerships the partners are [Companies House officers](#companies-house-officer) instead.
Not to be confused with `UserRole.Partner`, the [agent](#agent)'s own role.

## Partnership

A `RiskingCase.IsRiskingCaseForDeclaringNumberOfKeyIndividuals`: `RiskingCaseForGeneralPartnership` or
`RiskingCaseForScottishPartnership`. Its `numberOfIndividuals` is an `Option[NumberOfPartners]`,
declared by the [agent](#agent) in `NumberOfKeyIndividualsController`. Not the same as
`BusinessType.Partnership`, which also includes LLPs and limited partnerships.

## Risking case

A sealed trait with two extensions, `RiskingCaseSeed` and `RiskingCaseWithBusinessType`.
The latter has one final case class per [business type](#business-type), for example `RiskingCaseForSoleTrader`, stored in the backend.

## Risking case seed

When an [agent](#agent), whom we cannot readily determine the business type of, is selected to open a risking case for the first time,
the backend creates a [`RiskingCaseSeed`](app/uk/gov/hmrc/agentriskingbackend/shared/RiskingCaseSeed.scala). This holds
the [agent](#agent)'s ARN, and is not tethered to a particular [internalUserId](#internaluserid) until a valid [agent](#agent) has accessed the frontend  
and answered questions to make the [business type](#business-type) known. Knowing the business type transitions
the `RiskingCaseSeed` to a [`RiskingCaseWithBusinessType`](#risking-case-with-business-type).

## Risking case with business type

A [`RiskingCaseWithBusinessType`](app/uk/gov/hmrc/agentriskingbackend/shared/RiskingCase.scala): a sealed trait with one final
case class per [business type](#business-type), for example `RiskingCaseForSoleTrader`, stored in the backend. It
holds the [agent](#agent)'s answers, including `numberOfIndividuals` and `hasOtherRelevantIndividuals`. Each
individual is a separate
[`IndividualProvidedDetails`](app/uk/gov/hmrc/agentriskingbackend/shared/individual/IndividualProvidedDetails.scala)
record that points to it through `riskingCaseReference`.

## Sole trader

A `RiskingCaseForSoleTrader` (`RiskingCase.IsSoleTrader`, `BusinessType.SoleTrader`). Its `numberOfIndividuals`
is always `Some(FiveOrLess(numberOfKeyIndividuals = 1))`, computed by the class rather than stored. Its single [key
individual](#key-individual) record is created by the sole trader task, and `hasOtherRelevantIndividuals` stays `None`.
