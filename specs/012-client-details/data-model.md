# Data Model: Client details overview

**Feature**: `012-client-details` | **Date**: 2026-12-04

No schema change. The feature reads existing tables.

## Sources

| Value | Table.column | Notes |
|-------|--------------|-------|
| email | `user_account.email` | `001` |
| dateOfBirth | `client_details.date_of_birth` | `002`; masked in logs |
| heightCm | `client_details.height_cm` | `002`; 100–250 |
| weightKg | `client_details.weight_kg` | `002`; numeric(4,1), 30.0–300.0 |
| phone | `client_details.phone` | `002`; nullable, E.164 |
| enteredAt | `client_details.created_at` | shown as the date in the device's zone |

## ClientDetails (response object)

Returned as `details` in the client's profile and in the coach's client detail; `null` when the
account has no `client_details` row (the coach's own training).

| Field | Type | Rules |
|-------|------|-------|
| email | string | |
| dateOfBirth | date | |
| heightCm | integer | |
| weightKg | number | one decimal |
| phone | string, nullable | |
| enteredAt | date | the day the details were entered |

## Derived in the app

| Value | Rule | Requirement |
|-------|------|-------------|
| age | whole years between `dateOfBirth` and today | FR-004 |
| summary | "{age} years · {heightCm} cm · {weightKg} kg" | FR-005, FR-007 |
| weight text | one decimal only when the weight has one | spec, Edge Cases |
| phone text | the number, or "Not added" | FR-001 |

## Access

| Reader | Endpoint | Rule |
|--------|----------|------|
| the client | `GET /api/v1/me/profile` | own account only |
| the coach | `GET /api/v1/coach/clients/{clientId}` | only a client of an active collaboration (`004` research R9); otherwise 404 |
