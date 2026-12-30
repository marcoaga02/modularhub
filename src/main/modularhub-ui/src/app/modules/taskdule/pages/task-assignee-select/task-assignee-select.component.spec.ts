import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NgModel } from '@angular/forms';
import { By } from '@angular/platform-browser';
import { provideTranslateService } from '@ngx-translate/core';
import { Select } from 'primeng/select';
import { UUID } from 'app/core/api/models/uuid';
import { AccountService } from 'app/core/api/services/account.service';
import { TaskUserResponse } from 'app/modules/taskdule/api/generated';
import { TaskAssigneeSelectComponent } from 'app/modules/taskdule/pages/task-assignee-select/task-assignee-select.component';

describe('TaskAssigneeSelectComponent', () => {
  const anna: TaskUserResponse = {
    userId: 'anna-id' as UUID,
    firstname: 'Anna',
    lastname: 'Neri',
    username: 'anna',
  };
  const mario: TaskUserResponse = {
    userId: 'mario-id' as UUID,
    firstname: 'Mario',
    lastname: 'Rossi',
    username: 'mario',
  };

  let fixture: ComponentFixture<TaskAssigneeSelectComponent>;
  let assignees: (TaskUserResponse | undefined)[];

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService({ lang: 'en' }),
        { provide: AccountService, useValue: { account: signal({ username: 'mario' }) } },
      ],
    });
    fixture = TestBed.createComponent(TaskAssigneeSelectComponent);
    fixture.componentRef.setInput('assignee', anna);
    fixture.componentRef.setInput('members', [anna, mario]);
    assignees = [];
    fixture.componentInstance.assigneeChange.subscribe((assignee) => assignees.push(assignee));
    await fixture.whenStable();
  });

  function select() {
    return fixture.debugElement.query(By.directive(Select));
  }

  function choose(assigneeId: UUID | null) {
    select().injector.get(NgModel).viewToModelUpdate(assigneeId);
  }

  it('should not allow to change the assignee when read only', async () => {
    fixture.componentRef.setInput('readOnly', true);
    await fixture.whenStable();

    expect(select()).toBeNull();
  });

  it('should offer nobody first, then the current user and the other members', () => {
    const { options } = select().componentInstance as Select;

    expect(options!.map(({ value }) => value)).toEqual([null, mario.userId, anna.userId]);
  });

  it('should emit the chosen assignee', () => {
    choose(mario.userId);

    expect(assignees).toEqual([mario]);
  });

  it('should emit no assignee when nobody is chosen', () => {
    choose(null);

    expect(assignees).toEqual([undefined]);
  });
});
