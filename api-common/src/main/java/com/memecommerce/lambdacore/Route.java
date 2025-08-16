package com.memecommerce.lambdacore;

import java.util.regex.Pattern;

record Route(String method, Pattern pattern, Handler handler) {}
