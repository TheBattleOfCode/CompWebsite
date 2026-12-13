# Battle of Code: Frontend

React 18 with Vite, Redux Toolkit Query and MUI 5.

## Scripts

| Command       | What it does                                                                           |
| ------------- | -------------------------------------------------------------------------------------- |
| `pnpm dev`    | Dev server on <http://localhost:5173>; `/api` is forwarded to the backend on port 8080 |
| `pnpm build`  | Production build in `build/`                                                           |
| `pnpm test`   | Vitest and Testing Library, with the API mocked by MSW                                 |
| `pnpm lint`   | ESLint (React, hooks, accessibility, import order)                                     |
| `pnpm format` | Prettier                                                                               |

Settings are listed in [.env.example](.env.example). Put overrides in `.env.local`.

## Structure

```
src/
  app/store.js            Redux store
  features/auth/          Session state (user and tokens), kept in localStorage
  services/api.js         All API endpoints; adds the bearer token and refreshes it once on a 401
  pages/                  One component per route
  components/             Navbar, route guard, shared UI
  utils/                  Errors, countries, problem labels, form validation
  test/                   MSW server and render helper for tests
```

Routes:

-   `/problems`, `/problems/:id`, `/standings`, `/submissions`, `/profile` and `/users/:username` are for
    any signed-in user.
-   `/problems/new` and `/problems/:id/edit` are for moderators and admins.
-   `/admin` is for admins only.

## Notes

-   Problem descriptions are rendered as Markdown with raw HTML disabled.
-   Generator code is never run in the browser: the server runs it in a sandbox.
-   A refresh token works only once. Concurrent requests that receive a 401 share a single refresh.
