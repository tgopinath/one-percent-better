import { test } from 'node:test';
import assert from 'node:assert/strict';
import { overallStreak, levelFor, friendshipId, mondayOf, challengeXp, localToday, acceptedShields, shieldBalances, shieldedDateSet, parseShields } from './rules';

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
  assert.equal(challengeXp('fest_pongal_kolam'), 20);
  assert.equal(localToday('Asia/Kolkata', new Date('2026-12-07T20:30:00Z')), '2026-12-08');
});

test('streak: shielded days that fall short are skipped, not missed', () => {
  const days = [
    { date: '2026-12-01', total: 1, completed: 1, challenge: false },
    { date: '2026-12-02', total: 1, completed: 0, challenge: false }, // shielded
    { date: '2026-12-03', total: 1, completed: 0, challenge: false }, // shielded
    { date: '2026-12-04', total: 1, completed: 1, challenge: false },
  ];
  assert.deepEqual(overallStreak(days, 1, '2026-12-04'), { current: 1, longest: 1 });
  assert.deepEqual(overallStreak(days, 1, '2026-12-04', new Set(['2026-12-02', '2026-12-03'])), { current: 2, longest: 2 });
});

test('shields: allowance of 4/month, rolls over to 14, same rules as the app', () => {
  assert.deepEqual([...shieldBalances([], '2026-01', '2026-06').values()], [4, 8, 12, 14, 14, 14]);
  const s = (id: string, start: string, end: string, createdOn: string) => ({ id, name: 'x', start, end, createdOn });
  // New user in December: 5 days is too many, 4 is fine.
  assert.equal(acceptedShields([s('a', '2026-12-10', '2026-12-14', '2026-12-10')], '2026-12').length, 0);
  assert.equal(acceptedShields([s('a', '2026-12-10', '2026-12-13', '2026-12-10')], '2026-12').length, 1);
  // Replayed in creation order; the one that overspends is dropped.
  const ids = acceptedShields([
    s('third', '2026-12-11', '2026-12-11', '2026-12-02'),
    s('second', '2026-12-06', '2026-12-07', '2026-12-01'),
    s('first', '2026-12-01', '2026-12-03', '2026-12-01'),
  ], '2026-12').map((x) => x.id);
  assert.deepEqual(ids, ['first', 'third']);
  // Backdating more than one day, overlong and overlapping shields are ignored.
  assert.equal(acceptedShields([s('a', '2026-12-08', '2026-12-09', '2026-12-10')], '2025-01').length, 0);
  assert.equal(acceptedShields([s('a', '2026-12-09', '2026-12-10', '2026-12-10')], '2025-01').length, 1);
  assert.equal(acceptedShields([s('a', '2026-12-10', '2026-12-24', '2026-12-10')], '2025-01').length, 0);
  assert.equal(acceptedShields([s('a', '2026-12-10', '2026-12-12', '2026-12-10'), s('b', '2026-12-12', '2026-12-13', '2026-12-10')], '2025-01').length, 1);
  assert.deepEqual([...shieldedDateSet([s('a', '2026-12-30', '2027-01-01', '2026-12-30')], '2025-01')], ['2026-12-30', '2026-12-31', '2027-01-01']);
});

test('shields: malformed or deleted entries are ignored', () => {
  const parsed = parseShields([{ id: 'a', name: 'Pongal', start: '2027-01-14', end: '2027-01-17', createdOn: '2027-01-10' }, { id: 1 }, 'junk', { id: 'd', name: 'x', start: '2027-01-20', end: '2027-01-20', deleted: true }]);
  assert.equal(parsed.length, 2);
  assert.equal(acceptedShields(parsed, '2026-01').length, 1);
  assert.deepEqual(parseShields(undefined), []);
});
