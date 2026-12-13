package com.saedarm.bigblue;

/** Headless dedicated server (Fly.io). Port from args, PORT env, or 7777. */
public class Server {
    public static void main(String[] args) throws Exception {
        int port = 7777;
        if (args.length > 0) port = Integer.parseInt(args[0]);
        else if (System.getenv("PORT") != null) port = Integer.parseInt(System.getenv("PORT"));
        new Net.Host(port);
        System.out.println("Big Blue's Revenge server, protocol " + House.PROTOCOL + ", port " + port);
    }
}
