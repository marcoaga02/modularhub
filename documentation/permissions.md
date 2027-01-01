# Permissions

## How they work

Permissions are grouped by namespace: one for the core and one for each module. Users get them through roles:

- **System roles**: created at startup, read only. `ADMIN` belongs to the core and has every permission; each
  namespace has a role with the same code that grants all the permissions of its namespace.
- **Custom roles**: created from the Roles and permissions page, with hand-picked permissions.

## Rules

- **Prefix**: a permission is named `<NAMESPACE>:<PERMISSION>`. The application does not start if two namespaces have the
  same name or if a permission does not start with its own namespace, so two modules can never share a permission.
- **One scope per role**: every role belongs to exactly one namespace (its scope), chosen when the role is created
  and not changeable afterwards. A custom role can only contain permissions of its own namespace; a user who needs
  permissions of several namespaces gets one role per namespace.
- **At least one permission**: a custom role, of the application or of the projects, cannot be saved without permissions.
- **Implicit read**: any permission of a module allows viewing its data.
- **Hidden actions**: the frontend does not show actions the user is not allowed to perform. A disabled action means a
  data constraint (e.g. deleting your own account), not a missing permission.

## Catalog

### Core (`CORE`)

| Permission             | Allows                                                             | Endpoints                                 |
|------------------------|--------------------------------------------------------------------|-------------------------------------------|
| `CORE:ROLE_MANAGEMENT` | Viewing, creating, editing and deleting roles; reading the catalog | `/roles`, `/roles/{uuid}`, `/permissions` |

### Taskdule (`TASKDULE`)

| Permission                         | Allows                                                                                       | Endpoints                                                                          |
|------------------------------------|----------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------|
| `TASKDULE:PROJECT_READ`            | Entering Taskdule and viewing the projects the user is a member of                           | `GET /taskdule/projects`, `GET /taskdule/projects/{projectUuid}`                   |
| `TASKDULE:PROJECT_CREATE`          | Creating projects, becoming their admin                                                      | `POST /taskdule/projects`                                                          |
| `TASKDULE:PROJECT_JOIN_ALL`        | Becoming an admin of every new project; viewing the other projects and joining them as admin | `GET /taskdule/joinable-projects`, `POST /taskdule/projects/{projectUuid}/join`    |
| `TASKDULE:PROJECT_ROLE_MANAGE`     | Creating, editing and deleting the project roles                                             | `POST /taskdule/project-roles`, `PUT`, `DELETE /taskdule/project-roles/{roleUuid}` |
| `TASKDULE:DEFAULT_WORKFLOW_MANAGE` | Configuring the states and transitions of the default workflow                               | `POST`, `PUT`, `DELETE` under `/taskdule/default-workflow`                         |

Any Taskdule permission also allows entering the module and viewing the default workflow
(`GET /taskdule/default-workflow`) and the project roles (`GET /taskdule/project-roles`).

#### Project roles

The permissions above decide what a user can do outside the projects. What they can do inside a project depends only on
their role in that project, and no permission above replaces it. The roles are shared by all the projects, every member
has exactly one, and they are made of these permissions:

| Project permission | Allows                                                                     | Coordinator | Member | Observer |
|--------------------|----------------------------------------------------------------------------|-------------|--------|----------|
| `TASK_READ`        | Viewing the project with its tasks, members and workflow                   | yes         | yes    | yes      |
| `TASK_CREATE`      | Creating tasks, assigned to any member or to nobody                        | yes         | yes    | no       |
| `TASK_UPDATE`      | Editing name, description, priority, state, assignee and order of any task | yes         | yes    | no       |
| `TASK_DELETE`      | Deleting any task                                                          | yes         | no     | no       |
| `WORKFLOW_MANAGE`  | Configuring the states and transitions of the workflow of the project      | yes         | no     | no       |
| `MEMBER_MANAGE`    | Adding, removing and changing the role of members, except Administrators   | yes         | no     | no       |
| `PROJECT_UPDATE`   | Editing name and description of the project                                | no          | no     | no       |

- Four roles are created at the first startup. **Administrator** cannot be changed or deleted, has every permission and is
  the only one who can delete the project. **Coordinator**, **Member** and **Observer** can be edited and deleted like any
  other role; once deleted they are not created again.
- Every role has at least one permission and each of them includes viewing the project, its members, its workflow and its
  tasks: every member can. `TASK_READ` alone is for the roles that can only view.
- A user who is not a member does not see the project: it is not in the list and its endpoints answer 404. A member
  whose role lacks the required permission gets 403.
- Whoever creates a project becomes its Administrator, together with every active user with `TASKDULE:PROJECT_JOIN_ALL`
  (system roles `ADMIN` and `TASKDULE` included). From then on they are members like the others: they can be removed or get
  another role.
- Only an Administrator of the project can assign the Administrator role, or change the role of an Administrator or
  remove them: without that role, `MEMBER_MANAGE` answers 403.
- `TASKDULE:PROJECT_ROLE_MANAGE` and `CORE:ROLE_MANAGEMENT` are for trusted people only: whoever defines the roles can
  also add permissions to the ones they already have.
- Adding, removing or demoting members always leaves at least one active admin (not disabled). If the only admin is
  disabled or deleted from User Management, a user with `TASKDULE:PROJECT_JOIN_ALL` can join the project and appoint
  another one.
- A role assigned to at least one member cannot be deleted. Deleting a project also deletes its memberships.
- Only active users with at least one Taskdule permission can be added.
- A deleted task is no longer visible and does not count among the tasks of its state.
- Only members can be assigned a task. Removing a member leaves their tasks unassigned; deleting a user from User
  Management does the same in every project and removes their memberships.
- The name and the code are unique among all the projects, so the error on a duplicate can refer to a project the user
  does not see.

#### Projects and workflows

The project code cannot be changed after creation, and the code of a deleted project stays taken. A new project starts
with a copy of the default workflow, in the language of its creator: the default workflow has a state name for every
language, and changing it does not touch the existing projects. In a workflow exactly one state is initial, at least one
is final and the initial state cannot be final. A new task gets the key `<project code>-<n>` from a counter of the
project and starts at the end of the list, in the initial state; from there it moves only
to the states reachable from its current one through the transitions. Deleting a state that contains tasks moves them to
another state of the project, chosen by the user.

### User Management (`USER_MANAGEMENT`)

| Permission                             | Allows                                 | Endpoints                                                                                |
|----------------------------------------|----------------------------------------|------------------------------------------------------------------------------------------|
| `USER_MANAGEMENT:USER_READ`            | Viewing the user list and details      | `GET /user-management/users`, `GET /user-management/users/{uuid}`                        |
| `USER_MANAGEMENT:USER_CREATE`          | Creating users                         | `POST /user-management/users`                                                            |
| `USER_MANAGEMENT:USER_UPDATE`          | Editing existing users                 | `PUT /user-management/users/{uuid}`                                                      |
| `USER_MANAGEMENT:USER_DELETE`          | Deleting users                         | `DELETE /user-management/users/{uuid}`                                                   |
| `USER_MANAGEMENT:USER_ROLE_ASSIGNMENT` | Assigning and removing user roles      | `GET /user-management/users/assignable-roles`, `PUT /user-management/users/{uuid}/roles` |
| `USER_MANAGEMENT:USER_PASSWORD_RESET`  | Sending users the password reset email | `POST /user-management/users/{uuid}/reset-password`                                      |

Roles are changed only through `PUT /user-management/users/{uuid}/roles`, so `USER_MANAGEMENT:USER_ROLE_ASSIGNMENT` is
enough on its own:
the user create and update requests carry no roles, and a new user starts without any.

**Only an `ADMIN` manages an `ADMIN`.** Editing, deleting, changing the roles or resetting the password of a user with the
`ADMIN` role, even if disabled, and assigning that role to anyone, answer 403 to whoever does not have it, whatever their
permissions. Viewing is still allowed. The rule protects only `ADMIN`: whoever has
`USER_MANAGEMENT:USER_ROLE_ASSIGNMENT` can assign every other role, also to themselves.

## Sample roles

If no custom role exists, these roles are created at startup and can be edited like any other (disable them with
`MODULARHUB_SAMPLE_ROLES_ENABLED=false`). If all custom roles are deleted, they are created again at the next startup.

### Taskdule roles

| Permission                         | Project member | Project creator | Project configurator |
|------------------------------------|----------------|-----------------|----------------------|
| `TASKDULE:PROJECT_READ`            | yes            | yes             | yes                  |
| `TASKDULE:PROJECT_CREATE`          | no             | yes             | yes                  |
| `TASKDULE:PROJECT_JOIN_ALL`        | no             | no              | no                   |
| `TASKDULE:PROJECT_ROLE_MANAGE`     | no             | no              | yes                  |
| `TASKDULE:DEFAULT_WORKFLOW_MANAGE` | no             | no              | yes                  |

### User Management roles

| Permission                             | User viewer | User editor | User access manager |
|----------------------------------------|-------------|-------------|---------------------|
| `USER_MANAGEMENT:USER_READ`            | yes         | yes         | yes                 |
| `USER_MANAGEMENT:USER_CREATE`          | no          | no          | yes                 |
| `USER_MANAGEMENT:USER_UPDATE`          | no          | yes         | yes                 |
| `USER_MANAGEMENT:USER_DELETE`          | no          | no          | no                  |
| `USER_MANAGEMENT:USER_ROLE_ASSIGNMENT` | no          | no          | yes                 |
| `USER_MANAGEMENT:USER_PASSWORD_RESET`  | no          | yes         | no                  |

To also let the user access manager define roles, assign them the core system role (`CORE`) as well.
