package com.memecommerce.common.api;

import java.util.regex.Pattern;

record Route(String method, Pattern pattern, Handler handler) {}
