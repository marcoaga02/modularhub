import { TestBed } from '@angular/core/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Language, RoleSummary } from 'app/core/api/generated';
import { UUID } from 'app/core/api/models/uuid';
import { RoleNamePipe } from 'app/core/utils/pipes/role-name-pipe';

describe('RoleNamePipe', () => {
  const role: RoleSummary = {
    id: 'role-id' as UUID,
    namespace: 'USER_MANAGEMENT',
    admin: false,
    system: false,
    translations: [
      { language: Language.En, name: 'Operators', description: 'Operators description' },
      { language: Language.It, name: 'Operatori', description: 'Operatori description' },
    ],
  };

  let pipe: RoleNamePipe;
  let translateService: TranslateService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideTranslateService(), RoleNamePipe] });
    pipe = TestBed.inject(RoleNamePipe);
    translateService = TestBed.inject(TranslateService);
    translateService.setTranslation('it', {});
    translateService.setTranslation('en', {});
  });

  it('should follow the current language', () => {
    translateService.use('it');
    expect(pipe.transform(role)).toBe('Operatori');

    translateService.use('en');
    expect(pipe.transform(role)).toBe('Operators');
  });

  it('should use the default language before a language is chosen', () => {
    expect(pipe.transform(role)).toBe('Operators');
  });
});
