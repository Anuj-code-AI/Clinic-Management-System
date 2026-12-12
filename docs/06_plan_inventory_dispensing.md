# 06 — Inventory, Medicine Batches and Dispensing

## Goal

Track clinic medicine stock accurately and support dispensing against prescriptions without allowing negative or untraceable stock.

## Confirmed decisions

- Medicine dispensing is a separate action from prescription finalization.
- Inventory is batch-aware.
- Negative stock is prohibited.
- FEFO (first-expiry, first-out) should guide batch selection where applicable.
- Partial dispensing is allowed.
- Stock changes must be traceable through transactions.

## Scope

- Medicine catalogue.
- Medicine batch records with batch number, expiry and stock quantity.
- Stock receipt/opening balance/adjustment transactions.
- Dispensing records linked to patient/visit/prescription where applicable.
- Dispensing items with medicine, batch, quantity and unit.
- FEFO batch selection.
- Partial dispensing and remaining quantity tracking.
- Stock movement history and low-stock/expiry visibility if approved.
- Audit events and concurrency control.

## Design decisions required

Confirm with clinic:
- units of measure and conversion rules;
- whether medicines have variants/strength/form;
- how stock is received and who may adjust it;
- whether expired batches are blocked absolutely;
- how damaged/expired stock is written off;
- whether negative adjustments require approval;
- whether substitutions are allowed when prescribed medicine is unavailable;
- whether dispensing can occur without a prescription for walk-in/OTC cases.

Do not implement silent unit conversions or substitutions.

## Implementation order

1. Inspect prescription item schema from Phase 05.
2. Agree medicine catalogue attributes and units.
3. Design medicine, batch, stock transaction and dispensing schemas.
4. Add Flyway migration with constraints and indexes.
5. Implement medicine catalogue CRUD with role restrictions.
6. Implement stock receipt and adjustment workflows with reason and actor.
7. Implement FEFO batch allocation.
8. Implement dispensing transaction with row locking or atomic conditional updates to prevent overselling.
9. Support partial dispensing and calculate remaining quantities.
10. Ensure stock transaction records are created for every stock movement.
11. Add expiry/low-stock queries if approved.
12. Add audit events, tests and documentation.

## Critical consistency rules

- Never update stock quantity without a corresponding stock transaction.
- Never allow available quantity to become negative.
- FEFO selection must exclude expired or otherwise unusable batches.
- Concurrent dispensing must not oversell a batch.
- A dispensing operation and its stock transactions must commit or roll back together.
- Preserve the link between dispensed batch and prescription item for traceability.
- Do not rewrite finalized prescription content when stock availability differs; record approved substitution/exception explicitly.

## Audit actions

- `MEDICINE_CREATED` / `MEDICINE_UPDATED`
- `STOCK_RECEIVED`
- `STOCK_ADJUSTED`
- `STOCK_WRITTEN_OFF`
- `DISPENSING_CREATED`
- `DISPENSING_PARTIALLY_COMPLETED`
- `DISPENSING_COMPLETED`
- `DISPENSING_REVERSED` if reversal is supported.

Record actor, entity, quantities and reason as appropriate; avoid unnecessary patient clinical details.

## Tests to write

- Medicine validation and authorization.
- Stock receipt increases the correct batch.
- Every stock movement creates a transaction.
- FEFO selects earliest valid expiry first.
- Expired batches are not dispensed.
- Negative stock is rejected.
- Concurrent dispensing cannot oversell.
- Partial dispensing updates remaining quantity correctly.
- Dispensing links to the intended prescription items and batches.
- Transaction rollback leaves stock and ledger consistent.
- Audit events are persisted.

## Acceptance criteria

- [ ] Medicine and batch model approved.
- [ ] Stock receipts/adjustments are traceable.
- [ ] FEFO allocation works.
- [ ] Negative stock and concurrent overselling are prevented.
- [ ] Partial dispensing works.
- [ ] Every stock movement has a ledger transaction.
- [ ] Required audit events and tests are written.
- [ ] API and progress docs updated.

## Dependency

Requires Phase 05 prescription items for prescription-linked dispensing. Catalogue and stock receipt work can be developed independently after schema decisions, but do not implement prescription dispensing before the prescription contract is stable.
