# Role workspace composition packages

The backend keeps business rules in capability packages (`booking`, `provider`, `servicearea`, `catalog`, `support`, and others). Role packages under this directory are composition boundaries for role-only dashboard use cases and response DTOs.

| Role | Java package | Workspace responsibilities |
| --- | --- | --- |
| Customer | `workspace.customer` | Customer-only dashboard aggregation and orchestration |
| Provider | `workspace.provider` | Provider-only dashboard aggregation and orchestration |
| Service manager | `workspace.service_manager` | Assigned-scope operations and overview queries |
| Regional operator | `workspace.regional_operator` | Region-scoped operations and dashboard queries |
| Support agent | `workspace.support_agent` | Assigned support queue and agent dashboard queries |
| Admin | `workspace.admin` | Platform-wide administration aggregation |

`Role.java` remains the canonical role enum. Each role gets a composition package; Java uses underscores for multiword package segments. The Service Manager overview is the first implemented workspace controller in `service_manager`.

Controllers in a role package must enforce the role at the endpoint and delegate domain changes to existing capability services. Do not copy entities or repositories into role packages; that would create two sources of truth for booking, payment, location, or provider rules. Resource APIs remain in their capability package and must enforce both role and resource ownership there. Add role-only dashboard aggregation to `workspace.<role>.application` and its endpoint to `workspace.<role>.api` when needed.

## Existing capability ownership

- Customer booking, addresses, payments and quotations: `booking`, `payment`, `quotation`.
- Provider profile, verification, capabilities, areas, portfolio, finance and reviews: `provider`, `servicearea`, `payout`, `review`, `support`.
- Admin catalog, pricing, locations, finance, reports and settings: `catalog`, `location`, `payment`, `commission`, `payout`, `refund`, `reports`, `settings`, and related feature modules.
- Manager, regional and support workspace queries: role-specific composition belongs under `workspace`; changes still delegate to `admin`, `location`, `booking`, `provider`, or `support` capability services.
