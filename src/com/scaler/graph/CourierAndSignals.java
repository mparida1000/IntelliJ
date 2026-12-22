package com.scaler.graph;

import java.util.*;

/*
 * Problem Description (Hard)
A city has A junctions, numbered 0 to A-1, and M two-way roads. Road [u, v, w] takes w minutes to travel.

Signals: junction i has a period P[i]. You can leave it only when the current time is a multiple of P[i],
so you may have to wait.

Turbo: you can use it on at most K roads. On a road where you use it, the travel time becomes w / 2,
rounded down.

You start at junction 0 at time 0. Return the earliest time you can reach junction A-1,
or -1 if you can't reach it.

Constraints
2 <= A <= 10^5
1 <= M <= 2 * 10^5
0 <= K <= 10
1 <= P[i] <= 10^4
1 <= w <= 10^9

Example
A = 4, K = 1
P = [1, 5, 4, 1]
roads = [[0,1,4], [1,3,6], [0,2,7], [2,3,8]]
Output: 8

Explanation
Go 0 -> 1 in 4 minutes, wait until time 5, then use turbo on 1 -> 3 (3 minutes) and arrive at 8.
 *
 * Approach: Dijkstra on the state (junction, turbos used).
 *
 * Time Complexity: O((K+1) * (A + M) * log((K+1) * M))
 * Space Complexity: O((K+1) * (A + M))
 */
public class CourierAndSignals {

	private static class State {
		final int junction;
		final int used;    // turbos used so far
		final long time;   // arrival time at this junction

		State(int junction, int used, long time) {
			this.junction = junction;
			this.used = used;
			this.time = time;
		}
	}

	public long solve(int A, int[][] roads, int[] P, int K) {
		List<List<int[]>> graph = new ArrayList<>();
		for (int i = 0; i < A; i++) {
			graph.add(new ArrayList<>());
		}
		for (int[] road : roads) {
			graph.get(road[0]).add(new int[]{road[1], road[2]});
			graph.get(road[1]).add(new int[]{road[0], road[2]});
		}

		// best[i][j] = earliest arrival at junction i having used j turbos
		long[][] best = new long[A][K + 1];
		for (long[] row : best) {
			Arrays.fill(row, Long.MAX_VALUE);
		}
		best[0][0] = 0;

		PriorityQueue<State> pq = new PriorityQueue<>((x, y) -> Long.compare(x.time, y.time));
		//PriorityQueue<State> pq = new PriorityQueue<>(Comparator.comparingLong(state -> state.time)); works too
		pq.offer(new State(0, 0, 0));

		while (!pq.isEmpty()) {
			State curr = pq.poll();
			if (curr.junction == A - 1) {
				return curr.time;   // first time popped is the earliest
			}
			if (curr.time > best[curr.junction][curr.used]) {
				continue;           // outdated entry
			}

			// wait for the signal: round up to the next multiple of the period
			long period = P[curr.junction];
			long depart = (curr.time + period - 1) / period * period;

			for (int[] road : graph.get(curr.junction)) {
				int next = road[0];
				int w = road[1];
				relax(pq, best, next, curr.used, depart + w);             // normal
				if (curr.used < K) {
					relax(pq, best, next, curr.used + 1, depart + w / 2); // turbo
				}
			}
		}
		return -1;
	}

	private void relax(PriorityQueue<State> pq, long[][] best, int junction, int used, long time) {
		if (time < best[junction][used]) {
			best[junction][used] = time;
			pq.offer(new State(junction, used, time));
		}
	}

	public static void main(String[] args) {
		int A = 4;
		int[][] roads = {
				{0, 1, 4},
				{1, 3, 6},
				{0, 2, 7},
				{2, 3, 8}
		};
		int[] P = {1, 5, 4, 1};
		int K = 1;
		System.out.println(new CourierAndSignals().solve(A, roads, P, K)); // expected: 8
	}

	/**
	 * The problem in plain words
	 *
	 *   You are a courier. You start at point 0 and want to reach the last point as
	 *   early as possible.
	 *
	 *   - Each road takes some minutes.
	 *   - At each point there is a traffic signal that turns green only at certain
	 *     times. If the period is 5, it is green at minutes 0, 5, 10, 15…. If you
	 *     arrive at minute 4, you wait until 5.
	 *   - You have a turbo boost that you can use on at most K roads. It halves
	 *     that road's time.
	 *
	 *   Question: what is the earliest minute you can reach the destination?
	 *
	 *   Example
	 *
	 *                 6 min
	 *         (1) ------------- (3)  ← destination
	 *        / signal: every 5    \
	 *       / 4 min                \ 8 min
	 *     (0) -------------------- (2)
	 *    start        7 min      signal: every 4
	 *
	 *You have 1 turbo. The signal at point 0 has period 1, so you never wait
	 *   there.
	 *
	 *   Without turbo
	 *
	 *   Take the path 0 → 1 → 3:
	 *
	 *   ┌────────┬──────────────────────────────┐
	 *   │ Minute │         What happens         │
	 *   ├────────┼──────────────────────────────┤
	 *   │ 0      │ Leave point 0                │
	 *   ├────────┼──────────────────────────────┤
	 *   │ 4      │ Reach point 1, signal is red │
	 *   ├────────┼──────────────────────────────┤
	 *   │ 5      │ Signal turns green, leave    │
	 *   ├────────┼──────────────────────────────┤
	 *   │ 11     │ Reach point 3                │
	 *   └────────┴──────────────────────────────┘
	 *
	 *   With turbo on the first road (0 → 1)
	 *
	 *    ┌────────┬────────────────────────────────────┐
	 *   │ Minute │            What happens            │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 0      │ Leave with turbo (4 min becomes 2) │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 2      │ Reach point 1, signal is red       │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 5      │ Leave                              │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 11     │ Reach point 3                      │
	 *   └────────┴────────────────────────────────────┘
	 *
	 *   The turbo was wasted. You reached early and only waited longer.
	 *
	 *   With turbo on the second road (1 → 3)
	 *
	 *   ┌────────┬────────────────────────────────────┐
	 *   │ Minute │            What happens            │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 0      │ Leave point 0                      │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 4      │ Reach point 1                      │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 5      │ Leave with turbo (6 min becomes 3) │
	 *   ├────────┼────────────────────────────────────┤
	 *   │ 8      │ Reach point 3 ✅                   ││
	 *   └────────┴────────────────────────────────────┘
	 *    The other path, 0 → 2 → 3, gives 12 at best. So the answer is 8.
	 *
	 *   What makes it tricky
	 *
	 *   You have to decide two things together:
	 *
	 *   1. Which path to take.
	 *   2. Which road to use the turbo on.
	 *
	 *   That is why the code remembers two things: where you are and how many
	 *   turbos you have used.
	 *
	 *
	 *   SOLUTION
	 *
	 *    The solution is Dijkstra's shortest path, with one change: it tracks turbos
	 *   used as well as the location.
	 *
	 *   Step 1: What to remember
	 *
	 *   Instead of "I am at point 1", we store:
	 *
	 *   ▎ (point, turbos used, arrival time)
	 *
	 *   So "point 1 at minute 2, turbo used" and "point 1 at minute 4, turbo saved"
	 *   are kept separately.
	 *
	 *   best[point][used] holds the earliest arrival for each such case.
	 *
	 *   Step 2: Always expand the earliest one
	 *
	 *   A priority queue gives us the state with the smallest time. Start with (0,
	 *   0, 0).
	 *
	 *   Step 3: For each state, do three things
	 *
	 * a) Wait for green. Round the time up to the next multiple of the signal
	 *   period:
	 *
	 *   depart = (time + period - 1) / period * period;
	 *   // time 4, period 5  ->  5
	 *
	 *   b) Drive normally on each road:
	 *
	 *   arrive = depart + w;        // turbos used stays the same
	 *
	 *   c) Drive with turbo, if any are left:
	 *
	 *   arrive = depart + w / 2;    // turbos used + 1
	 *
	 *   If arrive beats best for that case, save it and add it to the queue.
	 *
	 *   Step 4: Stop
	 *
	 * The first time the destination comes out of the queue, that time is the answer. If the queue empties first, return -1.
	 *
	 * On our example
	 *
	 * Start: (point 0, 0 used, minute 0). There are four options:
	 *
	 * ┌─────────┬──────────┬──────────┐
	 * │  Go to  │  Normal  │  Turbo   │
	 * ├─────────┼──────────┼──────────┤
	 * │ Point 1 │ minute 4 │ minute 2 │
	 * ├─────────┼──────────┼──────────┤
	 * │ Point 2 │ minute 7 │ minute 3 │
	 * └─────────┴──────────┴──────────┘
	 *
	 *  Queue, earliest first:
	 *
	 *   ┌───────────────────────────┬─────────┬───────────────────────────────┐
	 *   │         Take out          │ Leave   │   What we find for point 3    │
	 *   │                           │   at    │                               │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 1, turbo used, min  │ 5       │ 11                            │
	 *   │ 2                         │         │                               │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 2, turbo used, min  │ 4       │ 12, worse, ignore             │
	 *   │ 3                         │         │                               │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 1, turbo saved, min │ 5       │ 11 normal, 8 with turbo       │
	 *   │  4                        │         │                               │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 2, turbo saved, min │ 8       │ nothing better                │
	 *   │  7                        │         │                               │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 0, turbo used, min  │ 7       │ nothing (only leads to 1 and  │
	 *   │ 7                         │         │ 2)                            │
	 *   ├───────────────────────────┼─────────┼───────────────────────────────┤
	 *   │ Point 3, turbo used, min  │         │ Answer: 8                     │
	 *   │ 8                         │         │                               │
	 *   └───────────────────────────┴─────────┴───────────────────────────────┘
	 *
	 *   In one line
	 *
	 *    Try every road both with and without turbo, always continue from the
	 *   earliest time, and keep a separate record for each number of turbos used.
	 */
}
