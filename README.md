# 💳 SpendSense

### AI-Powered Credit Card Transaction Monitoring & Fraud Detection System

![Java](https://img.shields.io/badge/Java-17+-orange)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5-green)
![React](https://img.shields.io/badge/React-18-blue)
![Python](https://img.shields.io/badge/Python-3.11-yellow)
![FastAPI](https://img.shields.io/badge/FastAPI-ML_Service-teal)
![Docker](https://img.shields.io/badge/Docker-Enabled-blue)

## 📌 Project Overview

SpendSense is a full-stack fintech application that simulates
credit card transactions, evaluates transaction risk using
machine learning and provides interactive spending analytics.

The application integrates a Java Spring Boot backend,
React frontend and a Python-based machine learning model
to demonstrate intelligent financial transaction monitoring.

## 📸 Application Dashboard

![SpendSense Dashboard](dashboard.png)

## 🚀 Key Features

- User authentication and BCrypt password hashing
- Virtual credit card management
- Real-time simulated transaction risk scoring
- Random Forest machine learning model
- Duplicate payment prevention using idempotency keys
- Concurrent transaction handling
- Interactive spending analytics
- Monthly budget management
- Card freezing and unfreezing
- Transaction filtering and CSV export
- RESTful API development
- Automated unit and integration testing

## 🛠️ Technology Stack

| Technology | Implementation |
|------------|----------------|
| Backend | Java, Spring Boot |
| Frontend | React.js, JavaScript, CSS |
| Database | H2, optional MySQL |
| Machine Learning | Random Forest, Scikit-learn |
| ML Service | Python, FastAPI |
| Authentication | BCrypt, HTTP Sessions |
| Testing | JUnit, Playwright |
| DevOps | Docker, GitHub Actions |
| Version Control | Git, GitHub |

## 🤖 Machine Learning

- Training Dataset: 30,000 synthetic transactions
- Algorithm: Random Forest Classifier
- Decision Trees: 32
- Risk Score Range: 0–100

| Risk Score | Transaction Decision |
|------------|----------------------|
| 0–39 | Approved |
| 40–79 | Review |
| 80–100 | Blocked |

Card restrictions and credit limits override model decisions.

## 👨‍💻 Author

**Aadesh Krushna Deshmukh**

- [GitHub](https://github.com/aadeshdeshmukh85-dev)
- [LinkedIn](https://www.linkedin.com/in/aadesh-deshmukh-939b0b434/)

> Educational fintech simulation using synthetic data.
> No real payment processing or banking integration.
