package me.Fupery.ArtMap.Utils;

import me.Fupery.ArtMap.ArtMap;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.concurrent.Callable;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

public class Scheduler {
    private static final AtomicInteger TASK_IDS = new AtomicInteger(10_000);
    private final ArtMap plugin;
    private final ThreadPoolExecutor asyncExecutor;
    public TaskScheduler SYNC = new TaskScheduler() {
        @Override
        public BukkitTask run(Runnable runnable) {
            return Bukkit.getScheduler().runTask(plugin, guarded(runnable));
        }

        @Override
        public BukkitTask runLater(Runnable runnable, int delay) {
            return Bukkit.getScheduler().runTaskLater(plugin, guarded(runnable), delay);
        }

        @Override
        public BukkitTask runTimer(Runnable runnable, int startDelay, int period) {
            return Bukkit.getScheduler().runTaskTimer(plugin, guarded(runnable), startDelay, period);
        }
    };
    public TaskScheduler ASYNC = new TaskScheduler() {
        @Override
        public BukkitTask run(Runnable runnable) {
            return submitAsync(runnable);
        }

        @Override
        public BukkitTask runLater(Runnable runnable, int delay) {
            return Bukkit.getScheduler().runTaskLater(plugin, () -> submitAsync(runnable), delay);
        }

        @Override
        public BukkitTask runTimer(Runnable runnable, int startDelay, int period) {
            return Bukkit.getScheduler().runTaskTimer(plugin, () -> submitAsync(runnable), startDelay, period);
        }
    };

    public Scheduler(ArtMap plugin) {
        this.plugin = plugin;
        int threads = Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 4));
        this.asyncExecutor = new ThreadPoolExecutor(
                threads,
                threads,
                30L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(128),
                new ArtMapThreadFactory(),
                new ThreadPoolExecutor.AbortPolicy()
        );
        this.asyncExecutor.allowCoreThreadTimeOut(true);
    }

    public TaskHandler getTaskHandler(BukkitRunnable runnable) {
        return new TaskHandler(runnable);
    }

    public void runSafely(Runnable runnable) {
        if (!Bukkit.getServer().isPrimaryThread()) {
            SYNC.run(runnable);
        } else {
            guarded(runnable).run();
        }
    }

    public void runEntity(Player player, Runnable runnable) {
        if (player == null || !plugin.isEnabled()) {
            return;
        }
        player.getScheduler().execute(plugin, guarded(runnable), null, 1L);
    }

    public void runRegion(Location location, Runnable runnable) {
        if (location == null || location.getWorld() == null || !plugin.isEnabled()) {
            return;
        }
        try {
            Bukkit.getRegionScheduler().execute(plugin, location, guarded(runnable));
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not schedule ArtMap region task at " + location, exception);
        }
    }

    public <T> T callSync(Callable<T> callable) {
        if (!Bukkit.getServer().isPrimaryThread()) {
            final BukkitFuture<T> future = new BukkitFuture<>(callable);
            future.run();
            synchronized (future.getLock()) {
                while (!future.isReady()) {
                    try {
                        future.getLock().wait();
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                        return null;
                    }
                }
            }

            return future.get();
        }
        
        try {
            return callable.call();
        } catch (Exception e) {
            ArtMap.instance().getLogger().log(Level.SEVERE,"Error in sync call!",e);
            return null;
        }
    }

    public void shutdown() {
        Bukkit.getScheduler().cancelTasks(plugin);
        asyncExecutor.shutdownNow();
    }

    public interface TaskScheduler {
        BukkitTask run(Runnable runnable);

        BukkitTask runLater(Runnable runnable, int delay);

        BukkitTask runTimer(Runnable runnable, int startDelay, int period);
    }

    public class TaskHandler {
        private BukkitRunnable runnable;

        private TaskHandler(BukkitRunnable runnable) {
            this.runnable = runnable;
        }

        public void run(boolean async) {
            if (async) ASYNC.run(runnable);
            else runnable.runTask(plugin);
        }

        public void runLater(boolean async, int delay) {
            if (async) ASYNC.runLater(runnable, delay);
            else runnable.runTaskLater(plugin, delay);
        }

        public void runTimer(boolean async, int startDelay, int period) {
            if (async) ASYNC.runTimer(runnable, startDelay, period);
            else runnable.runTaskTimer(plugin, startDelay, period);
        }
    }

    private BukkitTask submitAsync(Runnable runnable) {
        if (!plugin.isEnabled()) {
            return CancelledTask.INSTANCE;
        }
        ExecutorTask task = new ExecutorTask(plugin, false);
        try {
            Future<?> future = asyncExecutor.submit(() -> {
                if (!task.isCancelled()) {
                    guarded(runnable).run();
                }
            });
            task.setFuture(future);
        } catch (RejectedExecutionException exception) {
            task.cancel();
            plugin.getLogger().warning("ArtMap async work queue is full; dropping non-critical background work.");
        }
        return task;
    }

    private Runnable guarded(Runnable runnable) {
        return () -> {
            if (!plugin.isEnabled()) {
                return;
            }
            try {
                runnable.run();
            } catch (Throwable throwable) {
                plugin.getLogger().log(Level.SEVERE, "Unhandled ArtMap task failure", throwable);
            }
        };
    }

    private static final class ArtMapThreadFactory implements ThreadFactory {
        private final AtomicInteger index = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "ArtMap-worker-" + index.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    }

    private static class ExecutorTask implements BukkitTask {
        private final int taskId = TASK_IDS.incrementAndGet();
        private final Plugin owner;
        private final boolean sync;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private volatile Future<?> future;

        ExecutorTask(Plugin owner, boolean sync) {
            this.owner = owner;
            this.sync = sync;
        }

        void setFuture(Future<?> future) {
            this.future = future;
            if (cancelled.get()) {
                future.cancel(true);
            }
        }

        @Override
        public int getTaskId() {
            return taskId;
        }

        @Override
        public Plugin getOwner() {
            return owner;
        }

        @Override
        public boolean isSync() {
            return sync;
        }

        @Override
        public boolean isCancelled() {
            Future<?> current = future;
            return cancelled.get() || (current != null && current.isCancelled());
        }

        @Override
        public void cancel() {
            cancelled.set(true);
            Future<?> current = future;
            if (current != null) {
                current.cancel(true);
            }
        }
    }

    private static final class CancelledTask extends ExecutorTask {
        private static final CancelledTask INSTANCE = new CancelledTask();

        private CancelledTask() {
            super(null, false);
            cancel();
        }
    }

    public static class BukkitFuture<t> {
        private final AtomicBoolean isReady;
        private final AtomicReference<t> reference;
        private final Object lock;
        private final Callable<t> callable;

        BukkitFuture(Callable<t> callable) {
            this.isReady = new AtomicBoolean(false);
            this.reference = new AtomicReference<>(null);
            this.lock = new Object();
            this.callable = callable;
        }

        void run() {
            ArtMap.instance().getScheduler().SYNC.run(() -> {
                synchronized (lock) {
                    try {
                        reference.set(callable.call());
                    } catch (Exception e) {
                        ArtMap.instance().getLogger().log(Level.SEVERE,"Error in sync call!",e);
                    } finally {
                        isReady.set(true);
                        lock.notifyAll();
                    }
                }
            });
        }

        t get() {
            return reference.get();
        }

        Object getLock() {
            return lock;
        }

        boolean isReady() {
            return isReady.get();
        }
    }
}
