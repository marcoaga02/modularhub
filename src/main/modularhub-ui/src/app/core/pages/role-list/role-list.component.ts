import { Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-role-list',
  imports: [TranslatePipe],
  templateUrl: './role-list.component.html',
})
export class RoleListComponent {}
