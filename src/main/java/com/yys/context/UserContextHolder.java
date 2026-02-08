package com.yys.context;

public class UserContextHolder {
    public static final ThreadLocal<UserContext> tl=new ThreadLocal();

    public static void set(UserContext userContext){
        tl.set(userContext);
    }
    public static UserContext get(){
        return tl.get();
    }
    public static void remove(){
        tl.remove();
    }
}
