import { DestroyRef, inject } from '@angular/core';
import { catchError, concatMap, EMPTY, Observable, Subject } from 'rxjs';

export type WriteQueue = (write: Observable<unknown>) => void;

export function injectWriteQueue(reload: () => Observable<unknown>): WriteQueue {
  const writes = new Subject<Observable<unknown>>();
  writes.pipe(concatMap((write) => write)).subscribe();
  inject(DestroyRef).onDestroy(() => writes.complete());

  return (write) =>
    writes.next(
      write.pipe(
        catchError(() => {
          writes.next(reload().pipe(catchError(() => EMPTY)));
          return EMPTY;
        }),
      ),
    );
}
