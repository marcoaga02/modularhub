import { UUID } from 'app/core/api/models/uuid';
import { ProjectMemberCandidateResponse } from 'app/modules/taskdule/api/generated';
import { filterCandidates } from 'app/modules/taskdule/pages/project-member-add/project-member-add.utils';

describe('filterCandidates', () => {
  const mario = candidate('Mario', 'Rossi', 'supermario');
  const luisa = candidate('Luisa', 'Bianchi', 'l.bianchi');
  const candidates = [mario, luisa];

  function candidate(
    firstname: string,
    lastname: string,
    username: string,
  ): ProjectMemberCandidateResponse {
    return { userId: username as UUID, firstname, lastname, username };
  }

  it('should keep every candidate without a text', () => {
    expect(filterCandidates(candidates, '  ')).toEqual(candidates);
  });

  it.each(['mario r', 'rossi mario', 'SUPER', ' rossi '])(
    'should find a candidate by name in either order or username: "%s"',
    (text) => {
      expect(filterCandidates(candidates, text)).toEqual([mario]);
    },
  );

  it('should find nobody when nothing matches', () => {
    expect(filterCandidates(candidates, 'carla')).toEqual([]);
  });
});
