package com.ff.easydrag;

interface IShizukuUserService {
    int exec(String cmd) = 1;
    String execOutput(String cmd) = 2;
    void destroy() = 16777114;
}
