package com.screene.switcher;

interface IScreenSwitcherUserService {
    int swapDisplays(int topDisplayId, int bottomDisplayId);
    int toggleTopDisplayRotation(in int[] displayCandidates, boolean restore, int targetRotation);
    String getLastError();
    void destroy();
}
