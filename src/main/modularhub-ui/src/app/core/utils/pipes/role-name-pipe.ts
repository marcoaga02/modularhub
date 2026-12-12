import { inject, Pipe, PipeTransform } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { getRoleName, TranslatedRole } from 'app/core/utils/functions/role-name.utils';

@Pipe({
  name: 'roleName',
  pure: false,
})
export class RoleNamePipe implements PipeTransform {
  private readonly translateService = inject(TranslateService);

  transform(role: TranslatedRole): string {
    return getRoleName(role, this.translateService.getCurrentLang());
  }
}
