# Permissions

## How they work

Permissions are grouped by namespace: one for the core and one for each module. Users get them through roles:

- **System roles**: created at startup, read only. `ADMIN` belongs to the core and has every permission; each
  namespace has a role with the same code that grants all the permissions of its namespace.
- **Custom roles**: created from the Roles and permissions page, with hand-picked permissions.

## Rules

- **One scope per role**: every role belongs to exactly one namespace (its scope), chosen when the role is created
  and not changeable afterwards. A custom role can only contain permissions of its own namespace; a user who needs
  permissions of several namespaces gets one role per namespace.
- **Implicit read**: any permission of a module allows viewing its data.
- **Hidden actions**: the frontend does not show actions the user is not allowed to perform. A disabled action means a
  data constraint (e.g. deleting your own account), not a missing permission.

## Catalog

### Core (`CORE`)

| Permission        | Allows                                                    | Endpoints                                 |
|-------------------|-----------------------------------------------------------|-------------------------------------------|
| `ROLE_MANAGEMENT` | Viewing, creating and editing roles; reading the catalog  | `/roles`, `/roles/{uuid}`, `/permissions` |

### Taskdule (`TASKDULE`)

| Permission                | Allows                                                         | Endpoints                                                          |
|---------------------------|----------------------------------------------------------------|--------------------------------------------------------------------|
| `PROJECT_READ`            | Viewing the project list and their workflows                   | `GET /taskdule/projects`, `GET /taskdule/projects/{uuid}/workflow` |
| `PROJECT_CREATE`          | Creating projects                                              | `POST /taskdule/projects`                                          |
| `PROJECT_UPDATE`          | Editing the name and description                               | `PUT /taskdule/projects/{uuid}`                                    |
| `PROJECT_DELETE`          | Deleting projects                                              | `DELETE /taskdule/projects/{uuid}`                                 |
| `PROJECT_WORKFLOW_MANAGE` | Configuring the states and transitions of project workflows    | `POST`, `PUT`, `DELETE` under `/taskdule/projects/{uuid}/workflow` |
| `DEFAULT_WORKFLOW_MANAGE` | Configuring the states and transitions of the default workflow | `POST`, `PUT`, `DELETE` under `/taskdule/default-workflow`         |
| `TASK_CREATE`             | Creating tasks in the projects                                 | `POST /taskdule/projects/{uuid}/tasks`                             |

Any Taskdule permission also allows viewing the projects, their workflows, their tasks
(`GET /taskdule/projects/{uuid}/tasks`) and the default workflow (`GET /taskdule/default-workflow`). The project code cannot
be changed after creation, and the code of a deleted project stays taken. A new project starts with a copy of the
default workflow, in the language of its creator: the default workflow has a state name for every language, and changing
it does not touch the existing projects. In a workflow exactly one state is initial, at least one is final and the
initial state cannot be final. A new task gets the key `<project code>-<n>` from a counter of the project and starts at
the end of the list, in the initial state; deleting a state that contains tasks moves them to another state of the
project, chosen by the user. Taskdule has no sample roles yet.

### User Management (`USER_MANAGEMENT`)

| Permission             | Allows                                 | Endpoints                                                                                |
|------------------------|----------------------------------------|------------------------------------------------------------------------------------------|
| `USER_READ`            | Viewing the user list and details      | `GET /user-management/users`, `GET /user-management/users/{uuid}`                        |
| `USER_CREATE`          | Creating users                         | `POST /user-management/users`                                                            |
| `USER_UPDATE`          | Editing existing users                 | `PUT /user-management/users/{uuid}`                                                      |
| `USER_DELETE`          | Deleting users                         | `DELETE /user-management/users/{uuid}`                                                   |
| `USER_ROLE_ASSIGNMENT` | Assigning and removing user roles      | `GET /user-management/users/assignable-roles`, `PUT /user-management/users/{uuid}/roles` |
| `USER_PASSWORD_RESET`  | Sending users the password reset email | `POST /user-management/users/{uuid}/reset-password`                                      |

Roles are changed only through `PUT /user-management/users/{uuid}/roles`, so `USER_ROLE_ASSIGNMENT` is enough on its own:
the user create and update requests carry no roles, and a new user starts without any.

## Sample roles

If no custom role exists, these roles are created at startup and can be edited like any other (disable them with
`MODULARHUB_SAMPLE_ROLES_ENABLED=false`):

| Role                | Scope             | Permissions                                         |
|---------------------|-------------------|-----------------------------------------------------|
| User viewer         | `USER_MANAGEMENT` | `USER_READ`                                         |
| User editor         | `USER_MANAGEMENT` | `USER_UPDATE`, `USER_PASSWORD_RESET`                |
| User access manager | `USER_MANAGEMENT` | `USER_CREATE`, `USER_UPDATE`, `USER_ROLE_ASSIGNMENT` |

To also let the user access manager define roles, assign them the core system role (`CORE`) as well.

If all custom roles are deleted, these roles are created again at the next startup.
