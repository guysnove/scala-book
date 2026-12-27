---
chapter: 27
lesson: 2
---

# Classification and privacy

## Four levels of sensitivity

| Level | Meaning | Examples here | Handling |
|---|---|---|---|
| public | may be published | a published report | no restriction |
| internal | for employees; harmless if leaked | run logs, aggregate shares | role-based read |
| confidential | harm if leaked; business-sensitive | member-month totals (gold) | named roles, need to know |
| restricted | personal or health data: legal duty | claims, members, quarantine | masked, logged, minimum necessary |

Classification means deciding how sensitive each data set is. Then everyone handles it the same way. Most companies use a short ladder like this one. Public: may be published. Internal: for employees, harmless if it leaked, like our run logs. Confidential: harm if it leaked; our gold table, with paid amounts per member per month. And restricted: personal or health information, where the law puts duties on us. Every claim and member table is restricted. The level then decides the handling: who may read, whether values are masked, how access is logged. Four levels is enough. With ten, nobody remembers what they mean.

## Two kinds of personal data

| Direct identifiers | Quasi-identifiers |
|---|---|
| identify a person on their own | identify a person in combination |
| name, phone, email, address | date of birth, ZIP code, sex |
| member id, Medicare number, SSN | harmless alone, revealing together |
| mask or remove before sharing | generalize: year of birth, 3-digit ZIP |

Personal data, or PII, comes in two kinds. Direct identifiers identify a person on their own: a name, a phone number, an email address, a member ID, a Medicare or Social Security number. Before data is shared, these are masked or removed. Quasi-identifiers are the subtle ones. A date of birth, a ZIP code, sex: each is shared by thousands of people.

Combined, they can point to one person. Researchers have shown this repeatedly by re-identifying people in data sets that had their names removed. So quasi-identifiers are generalized: a year of birth instead of a date, the first three digits of a ZIP code instead of five.

## Health data in the US: PHI and HIPAA

<div class="cards"><div><h4>PHI</h4><p>Health information that identifies a person, held by a health plan, provider or clearinghouse, or their business associates.</p></div><div><h4>Minimum necessary</h4><p>Use and share only the minimum PHI needed for the purpose. In data terms: least privilege, column by column.</p></div><div><h4>De-identification</h4><p>Safe Harbor: remove 18 kinds of identifier (dates to year, ZIP to 3 digits…). Or an expert’s statistical determination.</p></div><div><h4>Our data</h4><p>Synthetic: no real person. We still treat it as PHI, so the controls are the ones a real plan needs.</p></div></div>

HIPAA is the US law about health data. The data that it protects is called PHI, protected health information. It is health information that identifies a person, held by a health plan like ours, a provider, or a clearinghouse, or by their business associates, such as a cloud data platform vendor. Two HIPAA ideas shape data platforms. Minimum necessary: use and share only the minimum PHI needed for the purpose. In data terms, that’s least privilege, down to individual columns.

And de-identification: the Safe Harbor method removes 18 kinds of identifier, generalizing dates to the year and ZIP codes to three digits in populous areas. The other method is a statistical determination by an expert. Our data is synthetic, but we treat it as PHI, so that the controls are exactly the ones a real health plan would need. This is not legal advice; real programs work with privacy officers and lawyers. But the engineering is ours to get right.

## Invented members, to have something to protect

{{output 27-009}}

To practice on realistic sensitive data, the chapter’s first job task creates a member directory: 20,000 synthetic members, one for every member ID in the claims. Names come from two short lists, the phone numbers use 555-01, a range for invented numbers, and emails use `example.com`, a domain reserved for examples. About one percent are flagged restricted: think of plan employees, whose records need extra protection.

## What the owner sees: everything

{{output 27-010}}

Here are the first three members, read by the owner identity, which sees the raw values. Names, full dates of birth, 5-digit ZIP codes, phone numbers, emails. By our standard, this data is restricted. Remember these rows. Later in this chapter, an engineer reads the same ones.
