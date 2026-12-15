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
@Order(1)
public class ServiceTimingAspect {
    private static final Logger LOG = LoggerFactory.getLogger(ServiceTimingAspect.class);

    @Around("execution(public * sumdu.edu.ua.core.service..*.*(..))")
    public Object time(ProceedingJoinPoint call) throws Throwable {
        long started = System.nanoTime();
        try {
            return call.proceed();
        } finally {
            LOG.info("Service timing {}: {} ms", call.getSignature().toShortString(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        }
    }
}