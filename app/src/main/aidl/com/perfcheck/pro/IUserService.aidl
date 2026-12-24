package com.perfcheck.pro;

interface IUserService {
    // Transaction id 16777114 is reserved by Shizuku for destroy().
    void destroy() = 16777114;

    // Runs a shell command with the privileges of the Shizuku server (adb shell, or root).
    String exec(String command) = 1;
}
