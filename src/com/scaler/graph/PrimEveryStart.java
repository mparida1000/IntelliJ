package com.scaler.graph;

import java.util.*;

/**
 * PRIM FROM EVERY START
 * Difficulty: Hard
 * Topics: Graphs, Minimum Spanning Tree, Union-Find
 *
 * PROBLEM
 * You are given a connected, undirected graph with n vertices, numbered 0 to n - 1.
 * Each edges[i] = [u, v, w] is an edge between u and v with weight w.
 * All weights are distinct. c[i] is the energy stored at vertex i.
 *
 * An explorer picks a start vertex s and a starting energy X >= 0.
 * She collects c[s] immediately, then repeats until every vertex is visited:
 * 1. Take the minimum-weight edge that connects a visited vertex to an
 * unvisited one. She cannot choose any other edge.
 * 2. Spend w energy to cross it. Her energy must not drop below 0.
 * 3. Collect the energy stored at the new vertex.
 *
 * Each vertex's energy is collected only once.
 * Moving between visited vertices is free.
 *
 * Return an array answer, where answer[s] is the minimum starting energy X
 * needed to visit all vertices when starting from s.
 *
 * EXAMPLE 1
 * Input: n = 3, edges = [[0,1,1],[0,2,5]], c = [0,4,0]
 * Output: [2,2,6]
 * Start 0: pay 1, collect 4, pay 5 -> needs 2
 * Start 1: collect 4, pay 1, pay 5 -> needs 2
 * Start 2: pay 5, pay 1, collect 4 -> needs 6
 *
 * EXAMPLE 2
 * Input: n = 3, edges = [[0,1,2],[1,2,3],[0,2,7]], c = [0,0,10]
 * Output: [5,5,0]
 * Start 0: pay 2, pay 3, collect 10 -> needs 5
 * Start 1: pay 2, pay 3, collect 10 -> needs 5
 * Start 2: collect 10, pay 3, pay 2 -> needs 0
 * The edge of weight 7 is never used.
 *
 * CONSTRAINTS
 * 1 <= n <= 2,000
 * n - 1 <= edges.length <= 200,000
 * 1 <= w <= 10^9, all weights are distinct
 * 0 <= c[i] <= 10^9
 * The graph is connected and has no self-loops.
 *
 * FOLLOW-UP
 * Can you solve it for n <= 200,000, without the O(n^2) step?
 */
public class PrimEveryStart {

    /** Brute force: run Prim's from every vertex. O(N * M log M) */
    static long[] bruteForce(int n, int[][] edges, long[] c) {
        List<List<int[]>> graph = new ArrayList<>();
        for (int i = 0; i < n; i++) graph.add(new ArrayList<>());
        for (int[] e : edges) {
            graph.get(e[0]).add(new int[]{e[1], e[2]});
            graph.get(e[1]).add(new int[]{e[0], e[2]});
        }
        long[] answer = new long[n];
        for (int s = 0; s < n; s++) {
            boolean[] seen = new boolean[n];
            PriorityQueue<int[]> heap = new PriorityQueue<>((a, b) -> Integer.compare(a[1], b[1]));
            seen[s] = true;
            heap.addAll(graph.get(s));
            long energy = c[s];
            while (!heap.isEmpty()) {
                int[] e = heap.poll();
                if (seen[e[0]]) continue;
                seen[e[0]] = true;
                energy -= e[1];                              // pay for the edge
                answer[s] = Math.max(answer[s], -energy);    // lowest point so far
                energy += c[e[0]];                           // collect energy
                heap.addAll(graph.get(e[0]));
            }
        }
        return answer;
    }

    /** Optimized: merge components from the cheapest edge up. O(M log M + N^2) */
    static long[] optimized(int n, int[][] edges, long[] c) {
        int[][] sorted = edges.clone();
        Arrays.sort(sorted, (a, b) -> Integer.compare(a[2], b[2]));

        long[] need = new long[n];       // need[x] = energy to finish x's component, starting at x
        long[] net = c.clone();          // net[id] = energy gained minus spent in component id
        int[] id = new int[n];           // which component a vertex is in
        List<List<Integer>> members = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            id[i] = i;
            members.add(new ArrayList<>(List.of(i)));
        }

        for (int[] e : sorted) {
            int a = e[0], b = e[1], w = e[2], A = id[a], B = id[b];
            if (A == B) continue;

            // Finish A, pay w, then we must have enough to finish B entering at b (and vice versa)
            long fromA = w - net[A] + need[b];
            long fromB = w - net[B] + need[a];
            for (int x : members.get(A)) need[x] = Math.max(need[x], fromA);
            for (int x : members.get(B)) need[x] = Math.max(need[x], fromB);

            net[A] += net[B] - w;        // merge B into A
            for (int x : members.get(B)) id[x] = A;
            members.get(A).addAll(members.get(B));
        }
        return need;
    }

    static void example(String title, long[] c, int[][] edges) {
        System.out.println(title);
        System.out.println("  brute force = " + Arrays.toString(bruteForce(c.length, edges, c)));
        System.out.println("  optimized   = " + Arrays.toString(optimized(c.length, edges, c)));
    }

    public static void main(String[] args) {     // vertices are numbered from 0
        example("Example 1: 0 --5-- 1", new long[]{2, 0}, new int[][]{{0, 1, 5}});
        example("Example 2: 1 --1-- 0 --5-- 2, vertex 1 holds 4",
                new long[]{0, 4, 0}, new int[][]{{0, 1, 1}, {0, 2, 5}});
        example("Example 3: triangle, vertex 2 holds 10",
                new long[]{0, 0, 10}, new int[][]{{0, 1, 2}, {1, 2, 3}, {0, 2, 7}});
    }
}
