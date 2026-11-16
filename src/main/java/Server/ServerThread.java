package Server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ServerThread extends Thread{

    Socket  socket;
    String clientUsername;

    public ServerThread(Socket _socket){
        socket = _socket;
    }

    @Override
    public void run(){
//        try {
//            System.out.println();
//        } catch (IOException e){
//            System.out.println("error : " + e.getMessage());
//        }
    }
}
