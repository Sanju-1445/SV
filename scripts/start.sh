#!/usr/bin/env bash
# =============================================
# SV Logics — Quick Start Script (Linux/macOS)
# =============================================
set -e

CYAN='\033[0;36m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${CYAN}"
echo "  ███████╗██╗   ██╗    ██╗      ██████╗  ██████╗ ██╗ ██████╗███████╗"
echo "  ██╔════╝██║   ██║    ██║     ██╔═══██╗██╔════╝ ██║██╔════╝██╔════╝"
echo "  ███████╗██║   ██║    ██║     ██║   ██║██║  ███╗██║██║     ███████╗"
echo "  ╚════██║╚██╗ ██╔╝    ██║     ██║   ██║██║   ██║██║██║     ╚════██║"
echo "  ███████║ ╚████╔╝     ███████╗╚██████╔╝╚██████╔╝██║╚██████╗███████║"
echo "  ╚══════╝  ╚═══╝      ╚══════╝ ╚═════╝  ╚═════╝ ╚═╝ ╚═════╝╚══════╝"
echo -e "${NC}"
echo -e "${GREEN}  SV Logics — E-Learning Platform${NC}"
echo -e "${GREEN}  Phase 1 MVP Quick Start${NC}"
echo ""

# Check Docker
if ! command -v docker &> /dev/null; then
  echo -e "${RED}❌ Docker is not installed. Please install Docker Desktop first.${NC}"
  exit 1
fi

if ! docker info &> /dev/null; then
  echo -e "${RED}❌ Docker daemon is not running. Please start Docker Desktop.${NC}"
  exit 1
fi

# Setup .env
if [ ! -f .env ]; then
  echo -e "${YELLOW}⚠️  .env file not found. Creating from .env.example...${NC}"
  cp .env.example .env
  
  # Auto-generate a random JWT secret
  JWT_SECRET=$(openssl rand -hex 32 2>/dev/null || node -e "console.log(require('crypto').randomBytes(32).toString('hex'))" 2>/dev/null || echo "CHANGE_ME_USE_STRONG_RANDOM_SECRET_AT_LEAST_256_BITS")
  sed -i "s/CHANGE_ME_USE_STRONG_RANDOM_SECRET_AT_LEAST_256_BITS/${JWT_SECRET}/" .env
  
  echo -e "${GREEN}✅ .env created with auto-generated JWT_SECRET${NC}"
  echo -e "${YELLOW}   → Review .env and change POSTGRES_PASSWORD and INTERNAL_SERVICE_SECRET${NC}"
  echo ""
fi

# Pull latest images
echo -e "${CYAN}📦 Pulling Docker images...${NC}"
docker compose pull postgres redis 2>/dev/null || true

# Start the stack
echo -e "${CYAN}🚀 Starting SV Logics stack...${NC}"
echo -e "   This takes 3–5 minutes on first run (building JARs)."
echo ""
docker compose up -d

# Wait for services
echo ""
echo -e "${CYAN}⏳ Waiting for core services to be healthy...${NC}"

wait_healthy() {
  local service=$1
  local url=$2
  local max=30
  local i=0
  
  while [ $i -lt $max ]; do
    if curl -sf "$url" > /dev/null 2>&1; then
      echo -e "${GREEN}✅ $service is ready${NC}"
      return 0
    fi
    sleep 5
    ((i++))
    echo -n "."
  done
  
  echo -e "${YELLOW}⚠️  $service is taking longer than expected. Check: docker compose logs $service${NC}"
}

echo ""
wait_healthy "API Gateway"  "http://localhost:8080/actuator/health"
wait_healthy "Auth Service" "http://localhost:8081/actuator/health"

echo ""
echo -e "${GREEN}════════════════════════════════════════════${NC}"
echo -e "${GREEN}  SV Logics is running!${NC}"
echo -e "${GREEN}════════════════════════════════════════════${NC}"
echo ""
echo -e "  ${CYAN}Main Website:${NC}     http://localhost:5173"
echo -e "  ${CYAN}Admin Console:${NC}    http://localhost:5174"
echo -e "  ${CYAN}API Gateway:${NC}      http://localhost:8080"
echo -e "  ${CYAN}Eureka:${NC}           http://localhost:8761"
echo ""
echo -e "  ${YELLOW}Create admin:${NC}"
echo -e "  1. Signup at http://localhost:5173/signup"
echo -e "  2. Promote to SUPER_ADMIN:"
echo -e "     docker compose exec postgres psql -U svlogics -d authdb -c \\"
echo -e "       \"UPDATE users SET role='SUPER_ADMIN' WHERE email='your@email.com';\""
echo ""
echo -e "  ${YELLOW}View logs:${NC}  docker compose logs -f"
echo -e "  ${YELLOW}Stop:${NC}       docker compose down"
echo ""
