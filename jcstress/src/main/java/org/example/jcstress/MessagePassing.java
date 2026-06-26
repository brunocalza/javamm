package org.example.jcstress;

import org.openjdk.jcstress.annotations.Actor;
import org.openjdk.jcstress.annotations.JCStressTest;
import org.openjdk.jcstress.annotations.Outcome;
import org.openjdk.jcstress.annotations.State;
import org.openjdk.jcstress.infra.results.II_Result;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

import static org.openjdk.jcstress.annotations.Expect.ACCEPTABLE;
import static org.openjdk.jcstress.annotations.Expect.ACCEPTABLE_INTERESTING;
import static org.openjdk.jcstress.annotations.Expect.FORBIDDEN;

public class MessagePassing {

    @JCStressTest
    @Outcome(id = {"0, 0", "0, 1", "1, 1"}, expect = ACCEPTABLE,             desc = "Consistent view of (flag, data)")
    @Outcome(id = "1, 0",                   expect = ACCEPTABLE_INTERESTING, desc = "Saw flag=1 but stale data=0 -- no happens-before")
    @State
    public static class Plain {
        int data;
        int flag;

        @Actor
        public void producer(II_Result r) {
            data = 1;
            flag = 1;
        }

        @Actor
        public void consumer(II_Result r) {
            r.r1 = flag;
            r.r2 = data;
        }
    }

    @JCStressTest
    @Outcome(id = {"0, 0", "0, 1", "1, 1"}, expect = ACCEPTABLE, desc = "Consistent view of (flag, data)")
    @Outcome(id = "1, 0",                   expect = FORBIDDEN,  desc = "release/acquire establishes happens-before")
    @State
    public static class AcqRel {
        static final VarHandle VH_FLAG;

        static {
            try {
                VH_FLAG = MethodHandles.lookup().findVarHandle(AcqRel.class, "flag", int.class);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        int data;
        int flag;

        @Actor
        public void producer(II_Result r) {
            data = 1;                          // plain payload write
            VH_FLAG.setRelease(this, 1);       // release guard write
        }

        @Actor
        public void consumer(II_Result r) {
            r.r1 = (int) VH_FLAG.getAcquire(this); // acquire guard read
            r.r2 = data;                           // plain payload read
        }
    }

    @JCStressTest
    @Outcome(id = {"0, 0", "0, 1", "1, 1"}, expect = ACCEPTABLE, desc = "Consistent view of (flag, data)")
    @Outcome(id = "1, 0",                   expect = FORBIDDEN,  desc = "volatile guard establishes happens-before")
    @State
    public static class Volatile {
        int data;
        volatile int flag;

        @Actor
        public void producer(II_Result r) {
            data = 1;
            flag = 1;
        }

        @Actor
        public void consumer(II_Result r) {
            r.r1 = flag;
            r.r2 = data;
        }
    }
}
