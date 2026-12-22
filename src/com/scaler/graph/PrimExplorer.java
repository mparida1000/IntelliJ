package com.scaler.graph;

import java.io.*;
import java.util.*;

/**
 * THE PRIM EXPLORER
 * Start at s with X energy and follow Prim's algorithm strictly.
 * Edge w costs w energy; each new vertex i gives c[i] energy; energy may never go below 0.
 * For each query (s, v): what is the minimum X that lets us reach v?
 *
 * Run the examples :  java PrimExplorer.java
 * Read from input  :  java PrimExplorer.java stdin < input.txt
 *   input format   :  N M Q, then c[1..N], then M lines "u v w", then Q lines "s v"
 *
 * IDEA
 *  1. Build the Kruskal tree: leaves are vertices, each inner node is an MST edge joining two
 *     components. Prim's always finishes a whole component before crossing the edge out of it.
 *  2. Describe any stretch of the walk by two numbers:
 *        net  = energy gained minus energy spent
 *        need = minimum starting energy to survive the stretch
 *  3. Going UP the tree (finishing components)  -> binary lifting.
 *     Going DOWN the tree (heading towards v)   -> heavy paths + jump pointers.
 */
public class PrimExplorer {

    /** A stretch of the walk. add() appends another stretch at the end. */
    static class Walk {
        long net, need;
        void add(long net2, long need2) {
            need = Math.max(need, need2 - net);
            net += net2;
        }
        void cross(long w) { add(-w, w); }   // pay for an edge
    }

    // ---------- Kruskal tree (vertices 0..n-1 are leaves, n..2n-2 are edges) ----------
    final int n, total, root, LOG;
    final long[] c, w;           // vertex energy, edge weight of an inner node
    final int[] parent, depth;
    final int[] door;            // door[x] = endpoint, inside component x, of the edge leaving x
    final int[] heavy, light;    // bigger and smaller child
    final int[] top;             // top of the heavy path containing x

    // Going up: from component x to its 2^j-th ancestor
    final int[][] up;
    final long[][] upNet, upNeed;
    // Going down a heavy path: from "just crossed edge D to its heavy side" to the next such edge
    final int[][] down;
    final long[][] downNet, downNeed;

    // ---------- Union-Find that also stores the walk from x to its root ----------
    final int[] dsu, stack;
    final long[] dNet, dNeed;

    int find(int x) {
        int size = 0;
        while (dsu[x] != x) { stack[size++] = x; x = dsu[x]; }
        for (int i = size - 2; i >= 0; i--) {          // path compression
            int a = stack[i], b = dsu[a];
            Walk t = new Walk();
            t.add(dNet[a], dNeed[a]);
            t.add(dNet[b], dNeed[b]);
            dNet[a] = t.net; dNeed[a] = t.need; dsu[a] = x;
        }
        return x;
    }

    PrimExplorer(int n, int[][] edges, long[] c) {
        this.n = n; this.c = c;
        total = 2 * n - 1; root = total - 1;
        LOG = 32 - Integer.numberOfLeadingZeros(total);
        w = new long[total];
        parent = new int[total]; depth = new int[total]; door = new int[total];
        heavy = new int[total]; light = new int[total]; top = new int[total];
        dsu = new int[total]; stack = new int[total];
        dNet = new long[total]; dNeed = new long[total];
        up = new int[LOG][total]; upNet = new long[LOG][total]; upNeed = new long[LOG][total];
        down = new int[LOG][total]; downNet = new long[LOG][total]; downNeed = new long[LOG][total];

        // STEP 1: Kruskal. Joining A and B creates a new node above both.
        int[] size = new int[total];
        for (int i = 0; i < total; i++) { dsu[i] = i; size[i] = 1; }
        int[][] sorted = edges.clone();
        Arrays.sort(sorted, (p, q) -> Integer.compare(p[2], q[2]));
        int node = n;
        for (int[] e : sorted) {
            int a = e[0], b = e[1], A = find(a), B = find(b);
            if (A == B) continue;
            // After finishing A: pay the edge, then explore all of B entering at b (and vice versa)
            Walk afterA = new Walk(), afterB = new Walk();
            afterA.cross(e[2]); afterA.add(c[b], 0); if (b != B) afterA.add(dNet[b], dNeed[b]);
            afterB.cross(e[2]); afterB.add(c[a], 0); if (a != A) afterB.add(dNet[a], dNeed[a]);
            dNet[A] = upNet[0][A] = afterA.net; dNeed[A] = upNeed[0][A] = afterA.need;
            dNet[B] = upNet[0][B] = afterB.net; dNeed[B] = upNeed[0][B] = afterB.need;
            door[A] = a; door[B] = b;
            parent[A] = parent[B] = dsu[A] = dsu[B] = node;
            w[node] = e[2];
            size[node] = size[A] + size[B];
            heavy[node] = size[A] >= size[B] ? A : B;
            light[node] = size[A] >= size[B] ? B : A;
            node++;
        }

        // STEP 2: depth, heavy paths and "up" jumps (parents always have larger ids)
        for (int j = 0; j < LOG; j++) up[j][root] = root;
        top[root] = root;
        for (int x = root - 1; x >= 0; x--) {
            int p = parent[x];
            depth[x] = depth[p] + 1;
            top[x] = heavy[p] == x ? top[p] : x;
            up[0][x] = p;
            for (int j = 1; j < LOG; j++) {
                int mid = up[j - 1][x];
                Walk t = new Walk();
                t.add(upNet[j - 1][x], upNeed[j - 1][x]);
                t.add(upNet[j - 1][mid], upNeed[j - 1][mid]);
                up[j][x] = up[j - 1][mid]; upNet[j][x] = t.net; upNeed[j][x] = t.need;
            }
        }

        // STEP 3: "down" jumps along heavy paths (the next node has a smaller id, so go upwards)
        for (int[] row : down) Arrays.fill(row, -1);
        for (int D = n; D < total; D++) {
            int start = door[heavy[D]];
            int next = leave(start, top[D]);
            if (next < n) continue;                    // start is the bottom of the path
            Walk t = new Walk();
            exploreAll(t, light[next], start);
            t.cross(w[next]);
            down[0][D] = next; downNet[0][D] = t.net; downNeed[0][D] = t.need;
            for (int j = 1; j < LOG && down[j - 1][D] >= 0; j++) {
                int mid = down[j - 1][D];
                if (down[j - 1][mid] < 0) break;
                t = new Walk();
                t.add(downNet[j - 1][D], downNeed[j - 1][D]);
                t.add(downNet[j - 1][mid], downNeed[j - 1][mid]);
                down[j][D] = down[j - 1][mid]; downNet[j][D] = t.net; downNeed[j][D] = t.need;
            }
        }
    }

    /** Where does the tree path from the heavy path starting at t down to vertex x leave it? */
    int leave(int x, int t) {
        while (top[x] != t) x = parent[top[x]];
        return x;
    }

    /** Append to walk: enter component comp at vertex x and visit all of it. */
    void exploreAll(Walk walk, int comp, int x) {
        walk.add(c[x], 0);
        int steps = depth[x] - depth[comp];
        for (int j = 0; steps > 0; j++, steps >>= 1)
            if ((steps & 1) == 1) { walk.add(upNet[j][x], upNeed[j][x]); x = up[j][x]; }
    }

    /** Minimum starting energy to reach v from s (0-based vertices). */
    long query(int s, int v) {
        Walk walk = new Walk();
        int x = s, t = top[root];                      // we stand at x, looking at heavy path t
        while (x != v) {
            int goal = leave(v, t), here = leave(x, t);
            if (depth[here] < depth[goal]) {           // v is deeper: finish light side, cross over
                exploreAll(walk, light[here], x);
                walk.cross(w[here]);
                for (int j = LOG - 1; j >= 0; j--) {   // jump as far as possible above goal
                    int next = down[j][here];
                    if (next >= 0 && depth[next] < depth[goal]) {
                        walk.add(downNet[j][here], downNeed[j][here]);
                        here = next;
                    }
                }
                x = door[heavy[here]];
                here = leave(x, t);
            }
            if (x == v) break;
            if (here != goal) {                        // finish heavy side, enter v's light side
                exploreAll(walk, heavy[goal], x);
                walk.cross(w[goal]);
                x = door[light[goal]];
            }
            t = light[goal];                           // continue inside the light side
        }
        return walk.need;
    }

    /** Simple version: really run Prim's. Slow, but easy to read and good for checking. */
    static long bruteForce(int n, int[][] edges, long[] c, int s, int v) {
        boolean[] seen = new boolean[n];
        seen[s] = true;
        Walk walk = new Walk();
        walk.add(c[s], 0);
        while (!seen[v]) {
            int[] best = null;
            for (int[] e : edges)
                if (seen[e[0]] != seen[e[1]] && (best == null || e[2] < best[2])) best = e;
            int y = seen[best[0]] ? best[1] : best[0];
            walk.cross(best[2]);
            walk.add(c[y], 0);
            seen[y] = true;
            if (y == v) break;
        }
        return walk.need;
    }

    // ---------- Examples ----------
    static void example(String title, long[] c, int[][] edges1, int[][] queries) {
        int[][] edges = new int[edges1.length][];
        for (int i = 0; i < edges.length; i++)
            edges[i] = new int[]{edges1[i][0] - 1, edges1[i][1] - 1, edges1[i][2]};
        PrimExplorer p = new PrimExplorer(c.length, edges, c);
        System.out.println(title);
        for (int[] q : queries)
            System.out.println("  " + q[0] + " -> " + q[1]
                    + " : fast = " + p.query(q[0] - 1, q[1] - 1)
                    + ", brute force = " + bruteForce(c.length, edges, c, q[0] - 1, q[1] - 1));
    }

    static void runExamples() {
        // 1 --5-- 2.  Start at 1 with energy c=2, edge costs 5, so we need 3 more.
        example("Example 1: two vertices",
                new long[]{2, 0}, new int[][]{{1, 2, 5}}, new int[][]{{1, 2}, {2, 1}});

        // 1 --3-- 2 --4-- 3.  From 1: pay 3 (need 3), collect 10, pay 4. Answer 3.
        example("Example 2: a line, energy found on the way",
                new long[]{0, 10, 0}, new int[][]{{1, 2, 3}, {2, 3, 4}}, new int[][]{{1, 3}, {3, 1}});

        // From 1 to 3 the direct edge costs 5, but Prim's must take the cheaper edge to 2 first.
        // Pay 1 + 5 = 6.
        example("Example 3: forced detour",
                new long[]{0, 0, 0}, new int[][]{{1, 2, 1}, {1, 3, 5}}, new int[][]{{1, 3}, {3, 2}});

        example("Example 4: the original sample",
                new long[]{1, 5, 0, 8, 2, 4},
                new int[][]{{1, 2, 4}, {2, 3, 7}, {1, 3, 9}, {3, 4, 2}, {4, 5, 6}, {2, 5, 11}, {5, 6, 3}},
                new int[][]{{1, 6}, {6, 1}, {3, 2}, {4, 4}});
    }

    static int readInt(StreamTokenizer in) throws IOException { in.nextToken(); return (int) in.nval; }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) { runExamples(); return; }
        StreamTokenizer in = new StreamTokenizer(new BufferedReader(new InputStreamReader(System.in)));
        int n = readInt(in), m = readInt(in), q = readInt(in);
        long[] c = new long[n];
        for (int i = 0; i < n; i++) c[i] = readInt(in);
        int[][] edges = new int[m][];
        for (int i = 0; i < m; i++) edges[i] = new int[]{readInt(in) - 1, readInt(in) - 1, readInt(in)};
        PrimExplorer p = new PrimExplorer(n, edges, c);
        StringBuilder out = new StringBuilder();
        while (q-- > 0) out.append(p.query(readInt(in) - 1, readInt(in) - 1)).append('\n');
        System.out.print(out);
    }
}
