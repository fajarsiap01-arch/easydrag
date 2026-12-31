package com.ff.easydrag;

interface IShizukuUserService {
    int exec(String cmd);
    String execOutput(String cmd);
    void destroy();
}
