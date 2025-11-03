const swaggerJsdoc = require('swagger-jsdoc');

const options = {
  definition: {
    openapi: '3.0.0',
    info: {
      title: 'Payment Gateway API',
      version: '1.0.0',
      description: 'Payment processing service for e-commerce checkout',
      contact: {
        name: 'Rizwan Moulvi',
        url: 'https://github.com/rizwanmoulvi'
      }
    },
    servers: [
      {
        url: 'http://localhost:3000',
        description: 'Development server'
      }
    ],
    tags: [
      {
        name: 'Payments',
        description: 'Payment processing endpoints'
      },
      {
        name: 'Webhooks',
        description: 'Payment provider webhooks'
      },
      {
        name: 'Health',
        description: 'Health check endpoints'
      }
    ]
  },
  apis: ['./src/routes/*.js']
};

module.exports = swaggerJsdoc(options);
