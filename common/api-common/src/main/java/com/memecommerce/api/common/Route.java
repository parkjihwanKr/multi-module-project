package com.memecommerce.api.common;

import java.util.regex.Pattern;

record Route(String method, Pattern pattern, Handler handler) {}
