import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Observable, Subject } from 'rxjs';
import { injectWriteQueue } from 'app/modules/taskdule/utils/functions/write-queue.utils';

let reload: Subject<null>;

@Component({ template: '' })
class HostComponent {
  readonly enqueue = injectWriteQueue(() => reload);
}

describe('injectWriteQueue', () => {
  let fixture: ComponentFixture<HostComponent>;
  let first: Subject<null>;
  let second: Subject<null>;

  beforeEach(() => {
    reload = new Subject();
    first = new Subject();
    second = new Subject();
    fixture = TestBed.createComponent(HostComponent);
  });

  function enqueue(...writes: Observable<null>[]) {
    writes.forEach((write) => fixture.componentInstance.enqueue(write));
  }

  function complete(write: Subject<null>) {
    write.next(null);
    write.complete();
  }

  it('should send a write only after the previous one is done', () => {
    enqueue(first, second);
    expect(second.observed).toBe(false);

    complete(first);

    expect(second.observed).toBe(true);
  });

  it('should still send the pending writes once destroyed', () => {
    enqueue(first, second);

    fixture.destroy();
    complete(first);

    expect(second.observed).toBe(true);
  });

  it('should reload after the pending writes when a write fails', () => {
    enqueue(first, second);

    first.error(new Error('bad request'));
    expect(reload.observed).toBe(false);
    complete(second);

    expect(reload.observed).toBe(true);
  });

  it('should go on with the next writes when the reload fails too', () => {
    const third = new Subject<null>();
    enqueue(first);
    first.error(new Error('bad request'));

    enqueue(third);
    reload.error(new Error('down'));

    expect(third.observed).toBe(true);
  });

  it('should not reload when the writes succeed', () => {
    enqueue(first);

    complete(first);

    expect(reload.observed).toBe(false);
  });
});
