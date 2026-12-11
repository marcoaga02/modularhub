# Permissions

## How they work

Permissions are grouped by namespace: one for the core and one for each module. Users get them through roles:

- **System roles**: created at startup, read only. `ADMIN` has every permission; each namespace has a role with the
  same code that grants all the permissions of its namespace.
- **Custom roles**: created from the Roles and permissions page, with hand-picked permissions.

## Rules

- **Implicit read**: any permission of a module allows viewing its data.
- **Hidden actions**: the frontend does not show actions the user is not allowed to perform. A disabled action means a
  data constraint (e.g. deleting your own account), not a missing permission.

## Catalog

### Core (`CORE`)

| Permission        | Allows                                                    | Endpoints                                 |
|-------------------|-----------------------------------------------------------|-------------------------------------------|
| `ROLE_MANAGEMENT` | Viewing, creating and editing roles; reading the catalog  | `/roles`, `/roles/{uuid}`, `/permissions` |

### User Management (`USER_MANAGEMENT`)

| Permission             | Allows                                   | Endpoints                           |
|------------------------|------------------------------------------|-------------------------------------|
| `USER_READ`            | Viewing the user list and details        | `GET /users`, `GET /users/{uuid}`   |
| `USER_CREATE`          | Creating users                           | `POST /users`                       |
| `USER_UPDATE`          | Editing existing users                   | `PUT /users/{uuid}`                 |
| `USER_DELETE`          | Deleting users                           | `DELETE /users/{uuid}`              |
| `USER_ROLE_ASSIGNMENT` | Assigning and removing user roles        | `GET /users/assignable-roles`       |
| `USER_PASSWORD_RESET`  | Sending users the password reset email   | `POST /users/{uuid}/reset-password` |

Without `USER_ROLE_ASSIGNMENT` the roles in the user form are read only and the backend rejects (403) requests that
create a user with roles or change the roles of an existing one. Roles can currently be changed only from the user
forms, so `USER_CREATE` or `USER_UPDATE` is also needed; a dedicated role assignment page will make
`USER_ROLE_ASSIGNMENT` sufficient on its own.

## Sample roles

If no custom role exists, these roles are created at startup and can be edited like any other (disable them with
`MODULARHUB_SAMPLE_ROLES_ENABLED=false`):

| Role                | Permissions                                                            |
|---------------------|------------------------------------------------------------------------|
| User viewer         | `USER_READ`                                                            |
| User editor         | `USER_UPDATE`, `USER_PASSWORD_RESET`                                   |
| User access manager | `USER_CREATE`, `USER_UPDATE`, `USER_ROLE_ASSIGNMENT`, `ROLE_MANAGEMENT` |

If all custom roles are deleted, these roles are created again at the next startup.
