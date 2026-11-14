package ra;

import ir.cfg.CFG;

public class RA {
    private final Allocations allocs = new Allocations();
    private RIG rig;

    public void allocate(CFG cfg) {
        rig = new RIG(cfg);

        
    }

    public Allocations allocs() {
        return allocs;
    }
}
