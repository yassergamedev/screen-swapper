package com.screene.switcher;

interface IScreenSwitcherUserService {
    int swapDisplays(int topDisplayId, int bottomDisplayId);
    String getLastError();
    void destroy();
}
