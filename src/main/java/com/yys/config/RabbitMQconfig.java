package com.yys.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class RabbitMQconfig {

    // 声明一个公共静态常量QUEUE_NAME，用于存储队列名称"json_queue"
    public static final String QUEUE_NAME = "json_queuevideo";

    // 声明一个公共静态常量EXCHANGE_NAME，用于存储交换机名称"training_exchange"
    public static final String EXCHANGE_NAME = "training_updates";

    // 声明一个公共静态常量ROUTING_KEY，用于存储路由键"training.routing.key"
    public static final String ROUTING_KEY = "training.routing.key";

    // 声明队列
    @Bean
    public Queue queue() {
        return new Queue(QUEUE_NAME, true); //队列持久化
    }

    // 声明交换器
    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    // 将队列与交换器绑定
    @Bean
    public Binding binding(Queue queue, TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }


    public static final String SOLUTION_QUEUE_NAME = "solution_queue";
    public static final String SOLUTION_EXCHANGE_NAME = "solution_exchange";
    public static final String SOLUTION_ROUTING_KEY = "solution.routing.key";

    @Bean
    public Queue solutionQueue() {
        return new Queue(SOLUTION_QUEUE_NAME, true);
    }

    @Bean
    public TopicExchange solutionExchange() {
        return new TopicExchange(SOLUTION_EXCHANGE_NAME);
    }

    @Bean
    public Binding bindingSolution(Queue solutionQueue, TopicExchange solutionExchange) {
        return BindingBuilder.bind(solutionQueue).to(solutionExchange).with(SOLUTION_ROUTING_KEY);
    }


//    // 队列名称
//    public static final String QUEUE_NAME_JSON = "json_queue";
//    public static final String QUEUE_NAME_XML = "xml_queue";
//
//    // 交换机名称
//    public static final String EXCHANGE_NAME = "training_exchange";
//
//    // 路由键
//    public static final String ROUTING_KEY_JSON = "training.routing.json";
//    public static final String ROUTING_KEY_XML = "training.routing.xml";
//
//    // 声明第一个队列
//    @Bean
//    public Queue jsonQueue() {
//        return new Queue(QUEUE_NAME_JSON, true);
//    }
//
//    // 声明第二个队列
//    @Bean
//    public Queue xmlQueue() {
//        return new Queue(QUEUE_NAME_XML, true);
//    }
//
//    // 声明交换器
//    @Bean
//    public TopicExchange exchange() {
//        return new TopicExchange(EXCHANGE_NAME);
//    }
//
//    // 绑定第一个队列到交换器
//    @Bean
//    public Binding bindingJsonQueue(TopicExchange exchange, Queue jsonQueue) {
//        return BindingBuilder.bind(jsonQueue).to(exchange).with("training.routing.json").noargs();
//    }
//
//    // 绑定第二个队列到交换器
//    @Bean
//    public Binding bindingXmlQueue(TopicExchange exchange, Queue xmlQueue) {
//        return BindingBuilder.bind(xmlQueue).to(exchange).with("training.routing.xml").noargs();
//    }

}



