import { test } from 'node:test';
import assert from 'node:assert/strict';
import { overallStreak, levelFor, friendshipId, mondayOf, challengeXp, localToday } from './rules';

test('streak: today never breaks, rest days skipped, misses reset current but keep longest', () => {
  const days = [
    { date: '2026-12-01', total: 2, completed: 2, challenge: false },
    { date: '2026-12-02', total: 2, completed: 2, challenge: false },
    { date: '2026-12-03', total: 2, completed: 0, challenge: false }, // missed
    { date: '2026-12-04', total: 0, completed: 0, challenge: false }, // rest
    { date: '2026-12-05', total: 2, completed: 2, challenge: false },
    { date: '2026-12-06', total: 2, completed: 0, challenge: false }, // today, not yet done
  ];
  assert.deepEqual(overallStreak(days, 2, '2026-12-06'), { current: 1, longest: 2 });
});

test('streak: challenge counts as an improvement', () => {
  const days = [{ date: '2026-12-06', total: 2, completed: 1, challenge: true }];
  assert.equal(overallStreak(days, 2, '2026-12-06').current, 1);
});

test('levels and helpers', () => {
  assert.equal(levelFor(0), 'Beginner');
  assert.equal(levelFor(600), 'Consistent');
  assert.equal(levelFor(99999), 'Master');
  assert.equal(friendshipId('b', 'a'), 'a_b');
  assert.equal(mondayOf('2026-12-10'), '2026-12-07');
  assert.equal(challengeXp('mit'), 45);
  assert.equal(challengeXp('unknown-custom'), 20);
  assert.equal(localToday('Asia/Kolkata', new Date('2026-12-07T20:30:00Z')), '2026-12-08');
});
