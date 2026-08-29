# Architecture decision records

ADRs capture decisions that are expensive or risky to reverse. They explain context and consequences; they are not meeting notes.

Create the next numbered file from this shape:

```markdown
# NNNN — Decision title

- Status: Proposed | Accepted | Superseded
- Date: YYYY-MM-DD

## Context

## Decision

## Consequences

## Verification
```

Add an ADR for changes to offline/network policy, storage format, architecture boundaries, background execution, scheduling strategy, exported components, or dismissal/recovery policy.

Current decisions:

- `0001`: native Android and offline-first scope.
- `0002`: exact challenge-gated dismissal.
- `0003`: ringing-only application-overlay exit guard.
- `0004`: stable sideload signing certificate.
- `0005`: internal persistence/scheduling/restore test boundaries.
- `0006`: system Force stop remains the reliability-alpha emergency recovery action.
