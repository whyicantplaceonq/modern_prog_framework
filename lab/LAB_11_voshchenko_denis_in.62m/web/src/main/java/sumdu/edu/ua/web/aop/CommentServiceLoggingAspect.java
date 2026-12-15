package sumdu.edu.ua.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Order(2)
public class CommentServiceLoggingAspect {
    private static final Logger LOG = LoggerFactory.getLogger(CommentServiceLoggingAspect.class);

    @Around("execution(public * sumdu.edu.ua.core.service.CommentService.delete(..))")
    public Object logDeleteCall(ProceedingJoinPoint call) throws Throwable {
        Object[] args = call.getArgs();
        long started = System.nanoTime();
        LOG.info("Calling CommentService.delete(bookId={}, commentId={})", args[0], args[1]);
        try {
            Object result = call.proceed();
            LOG.info("CommentService.delete(bookId={}, commentId={}) finished in {} ms", args[0], args[1],
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            return result;
        } catch (Throwable failure) {
            LOG.warn("CommentService.delete(bookId={}, commentId={}) failed in {} ms: {}", args[0], args[1],
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started), failure.getClass().getSimpleName());
            throw failure;
        }
    }
}