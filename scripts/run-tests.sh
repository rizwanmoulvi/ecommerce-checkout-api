#!/bin/bash

# Run all tests
echo "Running all tests..."

# Java tests
echo "Testing Java services..."
cd checkout-service
mvn clean test
if [ $? -ne 0 ]; then
    echo "Java tests failed!"
    exit 1
fi
cd ..

# Node.js tests
echo "Testing Node.js services..."
cd payment-gateway
npm test
if [ $? -ne 0 ]; then
    echo "Node.js tests failed!"
    exit 1
fi
cd ..

# Scala tests
echo "Testing Scala services..."
cd data-pipeline
sbt test
if [ $? -ne 0 ]; then
    echo "Scala tests failed!"
    exit 1
fi
cd ..

echo "All tests passed!"
