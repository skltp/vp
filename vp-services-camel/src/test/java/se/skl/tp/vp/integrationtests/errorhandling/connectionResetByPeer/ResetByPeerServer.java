package se.skl.tp.vp.integrationtests.errorhandling.connectionResetByPeer;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;

public class ResetByPeerServer {
    private static Channel channel;

    private static EventLoopGroup bossGroup;
    private static EventLoopGroup workerGroup;


    public static void startServer(int port, ServerBehavior behavior) throws InterruptedException {
        // Configure the server.
        bossGroup = new MultiThreadIoEventLoopGroup(1, NioIoHandler.newFactory());
        workerGroup = new MultiThreadIoEventLoopGroup(NioIoHandler.newFactory());
        try {
            ServerBootstrap b = new ServerBootstrap();
            b.childOption(ChannelOption.SO_LINGER, 0);
            b.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .handler(new LoggingHandler(LogLevel.INFO))
                    .childHandler(new ResetByPeerServerInitializer(null, behavior));

            channel = b.bind(port).sync().channel();

        } catch (InterruptedException | RuntimeException e) {
            stopServer();
            throw e;
        }
    }

    public static void stopServer(){
        if (channel != null) {
            channel.close().syncUninterruptibly();
            channel = null;
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully().syncUninterruptibly();
            bossGroup = null;
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully().syncUninterruptibly();
            workerGroup = null;
        }
    }

}
