import { ProjectMemberCandidateResponse } from 'app/modules/taskdule/api/generated';

/** Candidates whose name, in either order, or username contains the text, ignoring the case. */
export function filterCandidates(
  candidates: ProjectMemberCandidateResponse[],
  text: string,
): ProjectMemberCandidateResponse[] {
  const searched = text.trim().toLowerCase();

  return candidates.filter(({ firstname, lastname, username }) =>
    [`${firstname} ${lastname}`, `${lastname} ${firstname}`, username].some((value) =>
      value.toLowerCase().includes(searched),
    ),
  );
}
