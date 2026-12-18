import { PagedCriteria } from 'app/core/api/criteria';
import { ProjectSortField } from 'app/modules/taskdule/api/generated';

type ProjectFilter = {
  text?: string;
};

export class ProjectCriteria extends PagedCriteria {
  override filter: ProjectFilter;

  constructor(
    offset: number = 0,
    limit: number = 0,
    filter: ProjectFilter = {},
    sort: string = ProjectSortField.Name,
  ) {
    super(offset, limit, sort);
    this.filter = filter;
  }
}
