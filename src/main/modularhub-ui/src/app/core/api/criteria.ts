export abstract class PagedCriteria {
  offset: number;
  limit: number;
  sort: string;

  protected constructor(offset: number, limit: number, sort: string) {
    this.offset = offset;
    this.limit = limit;
    this.sort = sort;
  }

  get page(): number | undefined {
    return this.limit ? Math.floor((this.offset ?? 0) / this.limit) : undefined;
  }

  get size(): number | undefined {
    return this.limit || undefined;
  }
}
